package com.edustore.api.dto.checkout;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter @AllArgsConstructor
public class CheckoutResponse {
    private Long orderId;
    private String status;
    private Long subtotalPaise;
    private Long discountPaise;
    private Long gstPaise;
    private Long totalPaise;
    private String message;
}
