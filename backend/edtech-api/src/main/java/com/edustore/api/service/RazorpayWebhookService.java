package com.edustore.api.service;

import com.edustore.api.config.RazorpayProperties;
import com.edustore.api.entity.WebhookEvent;
import com.edustore.api.payment.PaymentSignatureVerifier;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class RazorpayWebhookService {
    private static final int MAX_WEBHOOK_BYTES = 1_000_000;

    private final RazorpayProperties razorpayProperties;
    private final ObjectMapper objectMapper;
    private final WebhookEventStore webhookEventStore;
    private final WebhookEventProcessor webhookEventProcessor;

    public RazorpayWebhookService(
            RazorpayProperties razorpayProperties,
            ObjectMapper objectMapper,
            WebhookEventStore webhookEventStore,
            WebhookEventProcessor webhookEventProcessor
    ) {
        this.razorpayProperties = razorpayProperties;
        this.objectMapper = objectMapper;
        this.webhookEventStore = webhookEventStore;
        this.webhookEventProcessor = webhookEventProcessor;
    }

    public void handle(byte[] rawBody, String signature, String eventId) {
        String secret = razorpayProperties.requireWebhookSecret();
        if (rawBody == null || rawBody.length == 0 || rawBody.length > MAX_WEBHOOK_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook request body");
        }
        if (!PaymentSignatureVerifier.isValid(rawBody, signature, secret)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Razorpay webhook signature");
        }
        if (eventId == null || eventId.isBlank() || eventId.length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Razorpay event ID is required");
        }

        JsonNode body = parse(rawBody);
        String eventType = body.path("event").asText(null);
        if (eventType == null || eventType.isBlank() || eventType.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Webhook event type is required");
        }
        String rawPayload = new String(rawBody, StandardCharsets.UTF_8);
        WebhookEvent event;
        try {
            event = webhookEventStore.persist(eventId, eventType, rawPayload);
        } catch (DataIntegrityViolationException ex) {
            event = webhookEventStore.findByProviderEventId(eventId)
                    .orElseThrow(() -> ex);
        }

        try {
            webhookEventProcessor.process(event.getId());
        } catch (RuntimeException ex) {
            webhookEventStore.recordProcessingFailure(event.getId(), ex);
            throw ex;
        }
    }

    private JsonNode parse(byte[] rawBody) {
        try {
            return objectMapper.readTree(rawBody);
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook JSON body");
        }
    }
}