package com.edustore.api.dto.payment;

public record VerifyPaymentResponse(
        Long paymentId,
        Long eduStoreOrderId,
        String razorpayPaymentId,
        String status,
        String orderStatus,
        boolean captured
) {}