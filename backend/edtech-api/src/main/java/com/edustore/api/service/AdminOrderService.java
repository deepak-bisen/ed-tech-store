package com.edustore.api.service;

import com.edustore.api.dto.admin.AdminOrderResponse;
import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminOrderService {
    private final OrderRepository orderRepository;

    public AdminOrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminOrderResponse> getOrders(
            LocalDate from,
            LocalDate to,
            OrderStatus orderStatus,
            PaymentStatus paymentStatus
    ) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "From date must not be after to date");
        }

        LocalDateTime fromInclusive = from == null ? null : from.atStartOfDay();
        LocalDateTime toExclusive = to == null ? null : to.plusDays(1).atStartOfDay();
        return orderRepository.findAdminOrderRows(fromInclusive, toExclusive, orderStatus, paymentStatus);
    }
}