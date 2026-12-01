package com.edustore.api.payment;

import java.time.LocalDateTime;

public interface RazorpayGateway {
    RazorpayOrder createOrder(long amountPaise, String currency, String receipt);

    RazorpayPayment fetchPayment(String paymentId);

    record RazorpayOrder(String id, long amountPaise, String currency) {}

    record RazorpayPayment(
            String id,
            String orderId,
            String status,
            long amountPaise,
            String currency,
            LocalDateTime createdAt,
            LocalDateTime capturedAt
    ) {}
}