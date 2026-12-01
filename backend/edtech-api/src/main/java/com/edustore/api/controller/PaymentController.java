package com.edustore.api.controller;

import com.edustore.api.dto.payment.CreatePaymentRequest;
import com.edustore.api.dto.payment.CreatePaymentResponse;
import com.edustore.api.dto.payment.VerifyPaymentRequest;
import com.edustore.api.dto.payment.VerifyPaymentResponse;
import com.edustore.api.service.PaymentService;
import com.edustore.api.service.RazorpayWebhookService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService paymentService;
    private final RazorpayWebhookService razorpayWebhookService;

    public PaymentController(PaymentService paymentService, RazorpayWebhookService razorpayWebhookService) {
        this.paymentService = paymentService;
        this.razorpayWebhookService = razorpayWebhookService;
    }

    @PostMapping("/create-order")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatePaymentResponse createOrder(
            @Valid @RequestBody CreatePaymentRequest request,
            Principal principal
    ) {
        return paymentService.createPayment(principal.getName(), request);
    }

    @PostMapping("/verify")
    public VerifyPaymentResponse verify(
            @Valid @RequestBody VerifyPaymentRequest request,
            Principal principal
    ) {
        return paymentService.verifyPayment(principal.getName(), request);
    }

    @PostMapping("/webhook")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void webhook(
            @RequestBody byte[] rawBody,
            @RequestHeader("X-Razorpay-Signature") String signature,
            @RequestHeader("X-Razorpay-Event-Id") String eventId
    ) {
        razorpayWebhookService.handle(rawBody, signature, eventId);
    }
}