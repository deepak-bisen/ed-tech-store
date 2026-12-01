package com.edustore.api.service;

import com.edustore.api.dto.admin.AdminOrderResponse;
import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminOrderServiceTest {
    @Mock private OrderRepository orderRepository;

    private AdminOrderService service;

    @BeforeEach
    void setUp() {
        service = new AdminOrderService(orderRepository);
    }

    @Test
    void passesInclusiveCalendarDateBoundsAndStatusesToRepository() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        when(orderRepository.findAdminOrderRows(
                from.atStartOfDay(), to.plusDays(1).atStartOfDay(), OrderStatus.PAID, PaymentStatus.CAPTURED
        )).thenReturn(List.of());

        service.getOrders(from, to, OrderStatus.PAID, PaymentStatus.CAPTURED);

        verify(orderRepository).findAdminOrderRows(
                from.atStartOfDay(), to.plusDays(1).atStartOfDay(), OrderStatus.PAID, PaymentStatus.CAPTURED
        );
    }

    @Test
    void passesOrderStatusFilterToRepository() {
        when(orderRepository.findAdminOrderRows(null, null, OrderStatus.PAID, null)).thenReturn(List.of());

        service.getOrders(null, null, OrderStatus.PAID, null);

        verify(orderRepository).findAdminOrderRows(null, null, OrderStatus.PAID, null);
    }

    @Test
    void passesPaymentStatusFilterToRepository() {
        when(orderRepository.findAdminOrderRows(null, null, null, PaymentStatus.FAILED)).thenReturn(List.of());

        service.getOrders(null, null, null, PaymentStatus.FAILED);

        verify(orderRepository).findAdminOrderRows(null, null, null, PaymentStatus.FAILED);
    }

    @Test
    void includesOrdersWithoutPaymentAttemptsWithNullPaymentStatus() {
        AdminOrderResponse order = new AdminOrderResponse(
                17L, "student@example.test", LocalDateTime.of(2026, 11, 30, 12, 0), 2500L,
                OrderStatus.CREATED, null, null
        );
        when(orderRepository.findAdminOrderRows(null, null, null, null)).thenReturn(List.of(order));

        List<AdminOrderResponse> result = service.getOrders(null, null, null, null);

        assertEquals(1, result.size());
        assertEquals(17L, result.getFirst().orderId());
        assertNull(result.getFirst().paymentStatus());
    }

    @Test
    void rejectsReversedDateRangeBeforeQuerying() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.getOrders(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 1), null, null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(orderRepository);
    }
}