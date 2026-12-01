package com.edustore.api.dto.admin;

import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;

import java.time.LocalDateTime;

public record AdminOrderResponse(
        Long orderId,
        String customerEmail,
        LocalDateTime orderDate,
        Long totalPaise,
        OrderStatus orderStatus,
        PaymentStatus paymentStatus,
        String paymentProvider
) {
}