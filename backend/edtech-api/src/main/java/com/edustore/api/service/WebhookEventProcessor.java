package com.edustore.api.service;

import com.edustore.api.entity.Payment;
import com.edustore.api.entity.WebhookEvent;
import com.edustore.api.repository.PaymentRepository;
import com.edustore.api.repository.WebhookEventRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class WebhookEventProcessor {
    private final WebhookEventRepository webhookEventRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentLifecycleService paymentLifecycleService;
    private final WebhookEventStore webhookEventStore;
    private final ObjectMapper objectMapper;

    public WebhookEventProcessor(
            WebhookEventRepository webhookEventRepository,
            PaymentRepository paymentRepository,
            PaymentLifecycleService paymentLifecycleService,
            WebhookEventStore webhookEventStore,
            ObjectMapper objectMapper
    ) {
        this.webhookEventRepository = webhookEventRepository;
        this.paymentRepository = paymentRepository;
        this.paymentLifecycleService = paymentLifecycleService;
        this.webhookEventStore = webhookEventStore;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void process(Long eventId) {
        WebhookEvent event = webhookEventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new IllegalStateException("Webhook event was not persisted"));
        if (Boolean.TRUE.equals(event.getProcessed())) {
            return;
        }

        JsonNode root = parse(event.getPayload());
        switch (event.getEventType()) {
            case "payment.captured" -> processCaptured(root);
            case "payment.failed" -> processFailed(root);
            case "payment.authorized" -> processAuthorized(root);
            case "order.paid" -> processOrderPaid(root);
            default -> {
                // Unknown provider events are safely persisted and acknowledged.
            }
        }
        webhookEventStore.markProcessed(event);
        webhookEventRepository.save(event);
    }

    private void processCaptured(JsonNode root) {
        JsonNode entity = entity(root, "payment");
        String providerOrderId = text(entity, "order_id");
        String providerPaymentId = text(entity, "id");
        String status = text(entity, "status");
        if (providerOrderId == null || providerPaymentId == null || !"captured".equals(status)) {
            throw new IllegalStateException("Malformed payment.captured event");
        }
        paymentRepository.findByProviderOrderIdForUpdate(providerOrderId).ifPresent(payment -> {
            validatePayment(entity, payment);
            paymentLifecycleService.markCaptured(payment, providerPaymentId, captureTime(root, entity));
        });
    }

    private void processFailed(JsonNode root) {
        JsonNode entity = entity(root, "payment");
        String providerOrderId = text(entity, "order_id");
        String providerPaymentId = text(entity, "id");
        if (providerOrderId == null) {
            throw new IllegalStateException("Malformed payment.failed event");
        }
        paymentRepository.findByProviderOrderIdForUpdate(providerOrderId).ifPresent(payment -> {
            validateOptionalPaymentDetails(entity, payment);
            paymentLifecycleService.markFailed(
                    payment,
                    providerPaymentId,
                    text(entity, "error_code"),
                    text(entity, "error_description")
            );
        });
    }

    private void processAuthorized(JsonNode root) {
        JsonNode entity = entity(root, "payment");
        String providerOrderId = text(entity, "order_id");
        String providerPaymentId = text(entity, "id");
        if (providerOrderId == null || providerPaymentId == null) {
            throw new IllegalStateException("Malformed payment.authorized event");
        }
        paymentRepository.findByProviderOrderIdForUpdate(providerOrderId).ifPresent(payment -> {
            validatePayment(entity, payment);
            paymentLifecycleService.markAuthorized(payment, providerPaymentId);
        });
    }

    private void processOrderPaid(JsonNode root) {
        JsonNode orderEntity = entity(root, "order");
        String providerOrderId = text(orderEntity, "id");
        if (providerOrderId == null || !"paid".equals(text(orderEntity, "status"))) {
            throw new IllegalStateException("Malformed order.paid event");
        }
        paymentRepository.findByProviderOrderIdForUpdate(providerOrderId).ifPresent(payment -> {
            if (number(orderEntity, "amount") != payment.getAmountPaise()
                    || number(orderEntity, "amount_paid") != payment.getAmountPaise()
                    || !payment.getCurrency().equals(text(orderEntity, "currency"))) {
                throw new IllegalStateException("Paid Razorpay order amount does not match EduStore order");
            }
            JsonNode paymentEntity = optionalEntity(root, "payment");
            String providerPaymentId = paymentEntity == null ? null : text(paymentEntity, "id");
            if (paymentEntity != null) {
                String paymentOrderId = text(paymentEntity, "order_id");
                if (paymentOrderId != null && !providerOrderId.equals(paymentOrderId)) {
                    throw new IllegalStateException("Razorpay payment belongs to a different provider order");
                }
            }
            paymentLifecycleService.markCaptured(payment, providerPaymentId, captureTime(root, orderEntity));
        });
    }

    private void validatePayment(JsonNode entity, Payment payment) {
        if (number(entity, "amount") != payment.getAmountPaise()
                || !payment.getCurrency().equals(text(entity, "currency"))) {
            throw new IllegalStateException("Razorpay payment amount does not match EduStore order");
        }
    }

    private void validateOptionalPaymentDetails(JsonNode entity, Payment payment) {
        JsonNode amount = entity.get("amount");
        JsonNode currency = entity.get("currency");
        if (amount != null && amount.canConvertToLong() && amount.asLong() != payment.getAmountPaise()) {
            throw new IllegalStateException("Razorpay failure amount does not match EduStore order");
        }
        if (currency != null && !currency.isNull() && !payment.getCurrency().equals(currency.asText())) {
            throw new IllegalStateException("Razorpay failure currency does not match EduStore order");
        }
    }

    private JsonNode entity(JsonNode root, String name) {
        JsonNode entity = optionalEntity(root, name);
        if (entity == null) {
            throw new IllegalStateException("Webhook event has no " + name + " entity");
        }
        return entity;
    }

    private JsonNode optionalEntity(JsonNode root, String name) {
        JsonNode entity = root.path("payload").path(name).path("entity");
        return entity.isMissingNode() || entity.isNull() ? null : entity;
    }

    private String text(JsonNode node, String name) {
        JsonNode value = node.get(name);
        return value == null || value.isNull() ? null : value.asText();
    }

    private long number(JsonNode node, String name) {
        JsonNode value = node.get(name);
        return value == null || !value.canConvertToLong() ? -1 : value.asLong();
    }

    private LocalDateTime captureTime(JsonNode root, JsonNode entity) {
        LocalDateTime eventTime = epochSeconds(root, "created_at");
        if (eventTime != null) {
            return eventTime;
        }
        LocalDateTime capturedAt = epochSeconds(entity, "captured_at");
        return capturedAt == null ? LocalDateTime.now() : capturedAt;
    }

    private LocalDateTime epochSeconds(JsonNode node, String name) {
        long seconds = number(node, name);
        return seconds < 0 ? null : LocalDateTime.ofInstant(Instant.ofEpochSecond(seconds), ZoneId.systemDefault());
    }

    private JsonNode parse(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (RuntimeException ex) {
            throw new IllegalStateException("Persisted webhook payload is invalid", ex);
        }
    }
}