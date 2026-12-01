package com.edustore.api.repository;

import com.edustore.api.dto.admin.AdminOrderResponse;
import com.edustore.api.entity.Order;
import com.edustore.api.entity.Payment;
import com.edustore.api.entity.User;
import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "razorpay.webhook-secret=")
@ActiveProfiles("test")
@Transactional
class AdminOrderRepositoryTest {
    @Autowired private UserRepository userRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PaymentRepository paymentRepository;

    @Test
    void filtersDatesAndStatusesAndUsesLatestPaymentAttempt() {
        User customer = new User();
        customer.setFullName("Admin Orders Test");
        customer.setEmail("admin-orders-" + UUID.randomUUID() + "@example.test");
        customer.setPasswordHash("test-only");
        customer = userRepository.saveAndFlush(customer);

        Order capturedOrder = saveOrder(customer, OrderStatus.PAID);
        Order failedOrder = saveOrder(customer, OrderStatus.FAILED);
        Order noPaymentOrder = saveOrder(customer, OrderStatus.CREATED);

        savePayment(capturedOrder, PaymentStatus.FAILED);
        savePayment(capturedOrder, PaymentStatus.CAPTURED);
        savePayment(failedOrder, PaymentStatus.FAILED);

        LocalDate today = LocalDate.now();
        var todayRows = orderRepository.findAdminOrderRows(
                today.atStartOfDay(), today.plusDays(1).atStartOfDay(), null, null
        );
        Set<Long> todayIds = orderIds(todayRows);
        assertTrue(todayIds.containsAll(Set.of(capturedOrder.getId(), failedOrder.getId(), noPaymentOrder.getId())));

        var previousDayRows = orderRepository.findAdminOrderRows(
                today.minusDays(1).atStartOfDay(), today.atStartOfDay(), null, null
        );
        assertFalse(orderIds(previousDayRows).contains(capturedOrder.getId()));

        var paidRows = orderRepository.findAdminOrderRows(null, null, OrderStatus.PAID, null);
        assertTrue(orderIds(paidRows).contains(capturedOrder.getId()));
        assertFalse(orderIds(paidRows).contains(failedOrder.getId()));

        var capturedRows = orderRepository.findAdminOrderRows(null, null, null, PaymentStatus.CAPTURED);
        assertTrue(orderIds(capturedRows).contains(capturedOrder.getId()));

        var failedPaymentRows = orderRepository.findAdminOrderRows(null, null, null, PaymentStatus.FAILED);
        assertFalse(orderIds(failedPaymentRows).contains(capturedOrder.getId()));
        assertTrue(orderIds(failedPaymentRows).contains(failedOrder.getId()));

        AdminOrderResponse noPaymentRow = todayRows.stream()
                .filter(row -> row.orderId().equals(noPaymentOrder.getId()))
                .findFirst()
                .orElseThrow();
        assertNull(noPaymentRow.paymentStatus());
        assertNull(noPaymentRow.paymentProvider());
    }

    private Order saveOrder(User customer, OrderStatus status) {
        Order order = new Order();
        order.setUser(customer);
        order.setStatus(status);
        order.setSubtotalPaise(2500L);
        order.setDiscountPaise(0L);
        order.setGstPaise(0L);
        order.setTotalPaise(2500L);
        return orderRepository.saveAndFlush(order);
    }

    private Payment savePayment(Order order, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setStatus(status);
        payment.setAmountPaise(order.getTotalPaise());
        payment.setCurrency("INR");
        return paymentRepository.saveAndFlush(payment);
    }

    private Set<Long> orderIds(java.util.List<AdminOrderResponse> rows) {
        return rows.stream().map(AdminOrderResponse::orderId).collect(Collectors.toSet());
    }
}