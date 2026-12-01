package com.edustore.api.dto.payment;

public record CreatePaymentResponse(
        Long paymentId,
        Long eduStoreOrderId,
        String razorpayOrderId,
        long amountPaise,
        String currency,
        String keyId,
        String status
) {}