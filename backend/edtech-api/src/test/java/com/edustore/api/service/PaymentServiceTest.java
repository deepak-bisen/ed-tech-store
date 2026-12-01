package com.edustore.api.service;

import com.edustore.api.config.RazorpayProperties;
import com.edustore.api.dto.payment.CreatePaymentRequest;
import com.edustore.api.dto.payment.CreatePaymentResponse;
import com.edustore.api.dto.payment.VerifyPaymentRequest;
import com.edustore.api.dto.payment.VerifyPaymentResponse;
import com.edustore.api.entity.Order;
import com.edustore.api.entity.Payment;
import com.edustore.api.entity.User;
import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.payment.RazorpayGateway;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock private OrderRepository orderRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private RazorpayGateway razorpayGateway;
    @Mock private EntitlementIssuanceService entitlementIssuanceService;

    private final RazorpayProperties properties = new RazorpayProperties();
    private Order order;
    private PaymentLifecycleService lifecycleService;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        properties.setKeyId("rzp_test_public");
        properties.setKeySecret("test-secret");
        lifecycleService = new PaymentLifecycleService(paymentRepository, orderRepository, entitlementIssuanceService);
        paymentService = new PaymentService(
                orderRepository, paymentRepository, razorpayGateway, properties, lifecycleService
        );
        User user = new User();
        user.setId(7L);
        user.setEmail("owner@example.com");
        user.setActive(true);
        order = new Order();
        order.setId(21L);
        order.setUser(user);
        order.setStatus(OrderStatus.CREATED);
        order.setTotalPaise(4800L);
        order.setExpiresAt(LocalDateTime.now().plusHours(1));
    }

    @Test
    void createPaymentUsesPersistedAmountAndReturnsExistingAttemptForRetryRequest() {
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));
        AtomicReference<Payment> savedPayment = new AtomicReference<>();
        when(paymentRepository.findByOrderIdOrderByCreatedAtDesc(21L)).thenAnswer(invocation ->
                savedPayment.get() == null ? List.of() : List.of(savedPayment.get())
        );
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(44L);
            savedPayment.set(payment);
            return payment;
        });
        when(razorpayGateway.createOrder(4800L, "INR", "edustore-44"))
                .thenReturn(new RazorpayGateway.RazorpayOrder("order_test44", 4800L, "INR"));

        CreatePaymentResponse first = paymentService.createPayment("owner@example.com", new CreatePaymentRequest(21L));
        CreatePaymentResponse repeated = paymentService.createPayment("owner@example.com", new CreatePaymentRequest(21L));

        assertEquals(4800L, first.amountPaise());
        assertEquals("order_test44", repeated.razorpayOrderId());
        assertEquals(PaymentStatus.CREATED.name(), repeated.status());
        assertEquals(OrderStatus.PENDING_PAYMENT, order.getStatus());
        verify(razorpayGateway, times(1)).createOrder(4800L, "INR", "edustore-44");
    }

    @Test
    void createPaymentRejectsAnotherUsersOrder() {
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.createPayment("other@example.com", new CreatePaymentRequest(21L)));

        assertEquals(403, exception.getStatusCode().value());
        verify(razorpayGateway, never()).createOrder(any(Long.class), any(), any());
    }

    @Test
    void createPaymentRejectsCancelledOrder() {
        order.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.createPayment("owner@example.com", new CreatePaymentRequest(21L)));

        assertEquals(409, exception.getStatusCode().value());
        verify(paymentRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPaymentRejectsExpiredOrder() {
        order.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.createPayment("owner@example.com", new CreatePaymentRequest(21L)));

        assertEquals(410, exception.getStatusCode().value());
        verify(paymentRepository, never()).saveAndFlush(any());
    }

    @Test
    void failedAttemptCanBeRetriedWithANewProviderOrder() {
        Payment failedAttempt = paymentAttempt();
        failedAttempt.setStatus(PaymentStatus.FAILED);
        failedAttempt.setProviderOrderId("order_old");
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderIdOrderByCreatedAtDesc(21L)).thenReturn(List.of(failedAttempt));
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(45L);
            return payment;
        });
        when(razorpayGateway.createOrder(4800L, "INR", "edustore-45"))
                .thenReturn(new RazorpayGateway.RazorpayOrder("order_retry45", 4800L, "INR"));

        CreatePaymentResponse response = paymentService.createPayment(
                "owner@example.com", new CreatePaymentRequest(21L)
        );

        assertEquals(45L, response.paymentId());
        assertEquals("order_retry45", response.razorpayOrderId());
        verify(razorpayGateway).createOrder(4800L, "INR", "edustore-45");
    }

    @Test
    void verifyRequiresValidSignatureAndCapturedProviderPaymentBeforeIssuingAccess() throws Exception {
        Payment payment = paymentAttempt();
        when(paymentRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(payment));
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));
        when(razorpayGateway.fetchPayment("pay_test44")).thenReturn(new RazorpayGateway.RazorpayPayment(
                "pay_test44", "order_test44", "captured", 4800L, "INR", null,
                LocalDateTime.of(2026, 1, 1, 12, 0)
        ));
        String signature = signature("order_test44|pay_test44", "test-secret");

        VerifyPaymentResponse response = paymentService.verifyPayment("owner@example.com",
                new VerifyPaymentRequest(44L, "order_test44", "pay_test44", signature));

        assertTrue(response.captured());
        assertEquals(PaymentStatus.CAPTURED.name(), response.status());
        assertEquals(OrderStatus.PAID.name(), response.orderStatus());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), payment.getCapturedAt());
        verify(entitlementIssuanceService).issueForCapturedPayment(payment, payment.getCapturedAt());
    }

    @Test
    void verifyRejectsInvalidSignatureWithoutFetchingProviderPayment() {
        Payment payment = paymentAttempt();
        when(paymentRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(payment));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.verifyPayment("owner@example.com",
                        new VerifyPaymentRequest(44L, "order_test44", "pay_test44", "invalid")));

        assertEquals(400, exception.getStatusCode().value());
        assertFalse(Boolean.TRUE.equals(payment.getSignatureVerified()));
        verify(razorpayGateway, never()).fetchPayment(any());
    }

    @Test
    void verifyRejectsWrongUserAndWrongProviderOrder() {
        Payment payment = paymentAttempt();
        when(paymentRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(payment));

        ResponseStatusException wrongUser = assertThrows(ResponseStatusException.class,
                () -> paymentService.verifyPayment("other@example.com",
                        new VerifyPaymentRequest(44L, "order_test44", "pay_test44", "signature")));
        ResponseStatusException wrongOrder = assertThrows(ResponseStatusException.class,
                () -> paymentService.verifyPayment("owner@example.com",
                        new VerifyPaymentRequest(44L, "order_other", "pay_test44", "signature")));

        assertEquals(403, wrongUser.getStatusCode().value());
        assertEquals(400, wrongOrder.getStatusCode().value());
        verify(razorpayGateway, never()).fetchPayment(any());
    }

    @Test
    void authorizedPaymentRemainsUncapturedAndIssuesNoEntitlements() throws Exception {
        Payment payment = paymentAttempt();
        when(paymentRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(payment));
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));
        when(razorpayGateway.fetchPayment("pay_test44")).thenReturn(new RazorpayGateway.RazorpayPayment(
                "pay_test44", "order_test44", "authorized", 4800L, "INR", null, null
        ));
        String signature = signature("order_test44|pay_test44", "test-secret");

        VerifyPaymentResponse response = paymentService.verifyPayment("owner@example.com",
                new VerifyPaymentRequest(44L, "order_test44", "pay_test44", signature));

        assertFalse(response.captured());
        assertEquals(PaymentStatus.AUTHORIZED.name(), response.status());
        assertEquals("pay_test44", payment.getProviderPaymentId());
        verify(entitlementIssuanceService, never()).issueForCapturedPayment(any(), any());
    }

    @Test
    void duplicateVerificationDoesNotFetchOrIssueTwice() throws Exception {
        Payment payment = paymentAttempt();
        when(paymentRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(payment));
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));
        when(razorpayGateway.fetchPayment("pay_test44")).thenReturn(new RazorpayGateway.RazorpayPayment(
                "pay_test44", "order_test44", "captured", 4800L, "INR", null, LocalDateTime.now()
        ));
        VerifyPaymentRequest request = new VerifyPaymentRequest(
                44L, "order_test44", "pay_test44", signature("order_test44|pay_test44", "test-secret")
        );

        paymentService.verifyPayment("owner@example.com", request);
        paymentService.verifyPayment("owner@example.com", request);

        verify(razorpayGateway, times(1)).fetchPayment("pay_test44");
        verify(entitlementIssuanceService, times(1)).issueForCapturedPayment(any(), any());
    }

    private Payment paymentAttempt() {
        Payment payment = new Payment();
        payment.setId(44L);
        payment.setOrder(order);
        payment.setProviderOrderId("order_test44");
        payment.setAmountPaise(4800L);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.PENDING);
        return payment;
    }

    private String signature(String content, String secret) throws Exception {
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
        return java.util.HexFormat.of().formatHex(mac.doFinal(content.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
}