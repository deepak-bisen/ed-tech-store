package com.edustore.api.service;

import com.edustore.api.entity.Order;
import com.edustore.api.entity.Payment;
import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.repository.OrderRepository;
import com.edustore.api.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentLifecycleService {
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final EntitlementIssuanceService entitlementIssuanceService;

    public PaymentLifecycleService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            EntitlementIssuanceService entitlementIssuanceService
    ) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.entitlementIssuanceService = entitlementIssuanceService;
    }

    @Transactional
    public void markPending(Payment payment, String providerPaymentId) {
        if (payment.getStatus() != PaymentStatus.CREATED && payment.getStatus() != PaymentStatus.PENDING) {
            return;
        }
        setProviderPaymentId(payment, providerPaymentId);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setSignatureVerified(true);
        paymentRepository.save(payment);
    }

    @Transactional
    public void markAuthorized(Payment payment, String providerPaymentId) {
        if (isCaptured(payment.getStatus()) || payment.getStatus() == PaymentStatus.FAILED
                || payment.getStatus() == PaymentStatus.REFUNDED) {
            return;
        }
        setProviderPaymentId(payment, providerPaymentId);
        payment.setStatus(PaymentStatus.AUTHORIZED);
        payment.setSignatureVerified(true);
        paymentRepository.save(payment);
        Order order = orderRepository.findByIdForUpdate(payment.getOrder().getId()).orElseThrow();
        payment.setOrder(order);
        if (order.getStatus() != OrderStatus.PAID) {
            order.setStatus(OrderStatus.PENDING_PAYMENT);
            orderRepository.save(order);
        }
    }

    @Transactional
    public void markFailed(Payment payment, String providerPaymentId, String failureCode, String failureReason) {
        if (isCaptured(payment.getStatus()) || payment.getStatus() == PaymentStatus.REFUNDED) {
            return;
        }
        setProviderPaymentId(payment, providerPaymentId);
        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureCode(limit(failureCode, 100));
        payment.setFailureReason(limit(failureReason, 500));
        paymentRepository.save(payment);

        Order order = orderRepository.findByIdForUpdate(payment.getOrder().getId()).orElseThrow();
        payment.setOrder(order);
        if (order.getStatus() == OrderStatus.PAID) {
            return;
        }
        boolean anotherAttemptInProgress = paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId())
                .stream()
                .anyMatch(attempt -> !attempt.getId().equals(payment.getId()) && isInProgress(attempt.getStatus()));
        order.setStatus(anotherAttemptInProgress ? OrderStatus.PENDING_PAYMENT : OrderStatus.FAILED);
        orderRepository.save(order);
    }

    @Transactional
    public void markCaptured(Payment payment, String providerPaymentId, LocalDateTime capturedAt) {
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            return;
        }
        Order order = orderRepository.findByIdForUpdate(payment.getOrder().getId()).orElseThrow();
        payment.setOrder(order);

        if (isCaptured(payment.getStatus())) {
            if (hasText(payment.getProviderPaymentId()) && hasText(providerPaymentId)
                    && !payment.getProviderPaymentId().equals(providerPaymentId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Payment is already associated with another captured payment");
            }
            return;
        }
        if (order.getStatus() == OrderStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order already has a captured payment");
        }
        if (paymentRepository.findFirstByOrderIdAndStatusInOrderByIdAsc(
                order.getId(), List.of(PaymentStatus.CAPTURED, PaymentStatus.SUCCESS)
        ).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order already has a captured payment");
        }

        if (capturedAt == null) {
            capturedAt = LocalDateTime.now();
        }
        setProviderPaymentId(payment, providerPaymentId);
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setSignatureVerified(true);
        payment.setFailureCode(null);
        payment.setFailureReason(null);
        if (payment.getCapturedAt() == null) {
            payment.setCapturedAt(capturedAt);
        }
        paymentRepository.save(payment);

        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
        entitlementIssuanceService.issueForCapturedPayment(payment, payment.getCapturedAt());
    }

    public boolean isCaptured(PaymentStatus status) {
        return status == PaymentStatus.CAPTURED || status == PaymentStatus.SUCCESS;
    }

    private boolean isInProgress(PaymentStatus status) {
        return status == PaymentStatus.CREATED || status == PaymentStatus.PENDING || status == PaymentStatus.AUTHORIZED;
    }

    private void setProviderPaymentId(Payment payment, String providerPaymentId) {
        if (hasText(providerPaymentId)) {
            payment.setProviderPaymentId(providerPaymentId);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String limit(String value, int length) {
        if (value == null) {
            return null;
        }
        String safe = value.replaceAll("[\\p{Cntrl}]", " ").trim();
        return safe.length() <= length ? safe : safe.substring(0, length);
    }
}