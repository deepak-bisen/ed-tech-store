package com.edustore.api.service;

import com.edustore.api.entity.Order;
import com.edustore.api.entity.Payment;
import com.edustore.api.entity.User;
import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.repository.OrderRepository;
import com.edustore.api.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentLifecycleServiceTest {
    @Mock private PaymentRepository paymentRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private EntitlementIssuanceService entitlementIssuanceService;

    private PaymentLifecycleService lifecycleService;
    private Order order;
    private Payment payment;

    @BeforeEach
    void setUp() {
        lifecycleService = new PaymentLifecycleService(paymentRepository, orderRepository, entitlementIssuanceService);
        User user = new User();
        user.setEmail("student@example.com");
        order = new Order();
        order.setId(3L);
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        payment = new Payment();
        payment.setId(8L);
        payment.setOrder(order);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setAmountPaise(1250L);
    }

    @Test
    void failureMarksOrderRetryableAndDoesNotIssueEntitlements() {
        when(orderRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderIdOrderByCreatedAtDesc(3L)).thenReturn(List.of(payment));

        lifecycleService.markFailed(payment, "pay_failed", "BAD_REQUEST_ERROR", "Payment declined");

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(OrderStatus.FAILED, order.getStatus());
        assertEquals("BAD_REQUEST_ERROR", payment.getFailureCode());
        verify(entitlementIssuanceService, never()).issueForCapturedPayment(payment, null);
    }

    @Test
    void lateFailureCannotDowngradeCapturedPaymentOrPaidOrder() {
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setProviderPaymentId("pay_captured");
        order.setStatus(OrderStatus.PAID);

        lifecycleService.markFailed(payment, "pay_captured", "BAD_REQUEST_ERROR", "late failure");

        assertEquals(PaymentStatus.CAPTURED, payment.getStatus());
        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(orderRepository, never()).findByIdForUpdate(3L);
    }

    @Test
    void aSuccessfulCaptureIssuesAccessAndMarksOrderPaid() {
        LocalDateTime capturedAt = LocalDateTime.of(2026, 2, 1, 10, 0);
        when(orderRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(order));

        lifecycleService.markCaptured(payment, "pay_captured", capturedAt);

        assertEquals(PaymentStatus.CAPTURED, payment.getStatus());
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(capturedAt, payment.getCapturedAt());
        verify(entitlementIssuanceService).issueForCapturedPayment(payment, capturedAt);
    }

    @Test
    void repeatedCaptureForSameAttemptDoesNotIssueAccessTwice() {
        LocalDateTime capturedAt = LocalDateTime.of(2026, 2, 1, 10, 0);
        when(orderRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(order));

        lifecycleService.markCaptured(payment, "pay_captured", capturedAt);
        lifecycleService.markCaptured(payment, "pay_captured", capturedAt);

        verify(entitlementIssuanceService).issueForCapturedPayment(payment, capturedAt);
    }

    @Test
    void lateCaptureFromAnotherAttemptCannotReplaceAnAlreadyPaidOrder() {
        payment.setStatus(PaymentStatus.FAILED);
        payment.setProviderPaymentId("pay_old_failed");
        order.setStatus(OrderStatus.PAID);
        when(orderRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> lifecycleService.markCaptured(payment, "pay_late_capture", LocalDateTime.now()));

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals("pay_old_failed", payment.getProviderPaymentId());
        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(entitlementIssuanceService, never()).issueForCapturedPayment(payment, null);
    }

    @Test
    void captureIsRejectedWhenAnotherAttemptIsAlreadyCaptured() {
        payment.setStatus(PaymentStatus.FAILED);
        payment.setProviderPaymentId("pay_old_failed");
        Payment acceptedPayment = new Payment();
        acceptedPayment.setId(9L);
        acceptedPayment.setOrder(order);
        acceptedPayment.setStatus(PaymentStatus.CAPTURED);
        acceptedPayment.setProviderPaymentId("pay_accepted");
        when(orderRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(order));
        when(paymentRepository.findFirstByOrderIdAndStatusInOrderByIdAsc(
                3L, List.of(PaymentStatus.CAPTURED, PaymentStatus.SUCCESS)
        )).thenReturn(Optional.of(acceptedPayment));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> lifecycleService.markCaptured(payment, "pay_late_capture", LocalDateTime.now()));

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals("pay_old_failed", payment.getProviderPaymentId());
        assertEquals(PaymentStatus.CAPTURED, acceptedPayment.getStatus());
        assertEquals("pay_accepted", acceptedPayment.getProviderPaymentId());
        verify(entitlementIssuanceService, never()).issueForCapturedPayment(payment, null);
    }

    @Test
    void failedAttemptCanBeFollowedBySuccessfulRetry() {
        Payment failedAttempt = new Payment();
        failedAttempt.setId(8L);
        failedAttempt.setOrder(order);
        failedAttempt.setStatus(PaymentStatus.FAILED);
        payment.setId(9L);
        payment.setStatus(PaymentStatus.PENDING);
        when(orderRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderIdOrderByCreatedAtDesc(3L))
                .thenReturn(List.of(failedAttempt, payment));

        lifecycleService.markFailed(failedAttempt, "pay_failed", "BAD_REQUEST_ERROR", "declined");
        LocalDateTime capturedAt = LocalDateTime.of(2026, 2, 1, 10, 0);
        lifecycleService.markCaptured(payment, "pay_retry", capturedAt);

        assertEquals(PaymentStatus.FAILED, failedAttempt.getStatus());
        assertEquals(PaymentStatus.CAPTURED, payment.getStatus());
        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(entitlementIssuanceService).issueForCapturedPayment(payment, capturedAt);
    }
}