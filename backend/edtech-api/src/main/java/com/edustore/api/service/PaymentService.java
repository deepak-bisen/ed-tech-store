package com.edustore.api.service;

import com.edustore.api.config.RazorpayProperties;
import com.edustore.api.dto.payment.CreatePaymentRequest;
import com.edustore.api.dto.payment.CreatePaymentResponse;
import com.edustore.api.dto.payment.VerifyPaymentRequest;
import com.edustore.api.dto.payment.VerifyPaymentResponse;
import com.edustore.api.entity.Order;
import com.edustore.api.entity.Payment;
import com.edustore.api.entity.enums.OrderStatus;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.payment.PaymentSignatureVerifier;
import com.edustore.api.payment.RazorpayGateway;
import com.edustore.api.repository.OrderRepository;
import com.edustore.api.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentService {
    private static final String CURRENCY = "INR";

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final RazorpayGateway razorpayGateway;
    private final RazorpayProperties razorpayProperties;
    private final PaymentLifecycleService paymentLifecycleService;

    public PaymentService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            RazorpayGateway razorpayGateway,
            RazorpayProperties razorpayProperties,
            PaymentLifecycleService paymentLifecycleService
    ) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.razorpayGateway = razorpayGateway;
        this.razorpayProperties = razorpayProperties;
        this.paymentLifecycleService = paymentLifecycleService;
    }

    @Transactional
    public CreatePaymentResponse createPayment(String authenticatedEmail, CreatePaymentRequest request) {
        razorpayProperties.requireApiCredentials();
        if (request == null || request.orderId() == null || request.orderId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid checkout order ID is required");
        }

        Order order = orderRepository.findByIdForUpdate(request.orderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        verifyOwnership(order, authenticatedEmail);
        if (order.getStatus() == OrderStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order has already been paid");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cancelled orders cannot be paid");
        }
        if (order.getExpiresAt() != null && !order.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Checkout order has expired");
        }
        if (order.getStatus() != OrderStatus.CREATED && order.getStatus() != OrderStatus.PENDING_PAYMENT
                && order.getStatus() != OrderStatus.FAILED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order is not eligible for payment");
        }
        if (order.getTotalPaise() == null || order.getTotalPaise() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order has no payable amount");
        }

        List<Payment> attempts = paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId());
        if (attempts.stream().anyMatch(attempt -> paymentLifecycleService.isCaptured(attempt.getStatus()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order already has a captured payment");
        }
        for (Payment attempt : attempts) {
            if (isInProgress(attempt.getStatus())) {
                if (attempt.getProviderOrderId() != null && !attempt.getProviderOrderId().isBlank()) {
                    if (!order.getTotalPaise().equals(attempt.getAmountPaise())
                            || !CURRENCY.equals(attempt.getCurrency())) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Existing payment attempt does not match the checkout total");
                    }
                    return createResponse(attempt);
                }
                attempt.setStatus(PaymentStatus.FAILED);
                attempt.setFailureCode("INCOMPLETE_ATTEMPT");
                attempt.setFailureReason("Payment attempt had no provider order reference");
                paymentRepository.save(attempt);
            }
        }

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setAmountPaise(order.getTotalPaise());
        payment.setCurrency(CURRENCY);
        payment.setStatus(PaymentStatus.CREATED);
        payment.setSignatureVerified(false);
        paymentRepository.saveAndFlush(payment);

        String receipt = "edustore-" + payment.getId();
        RazorpayGateway.RazorpayOrder providerOrder = razorpayGateway.createOrder(
                payment.getAmountPaise(), CURRENCY, receipt
        );
        if (providerOrder == null || providerOrder.id() == null || providerOrder.amountPaise() != payment.getAmountPaise()
                || !CURRENCY.equals(providerOrder.currency())) {
            throw new IllegalStateException("Razorpay order response did not match the EduStore payable amount");
        }

        payment.setProviderReceipt(receipt);
        payment.setProviderOrderId(providerOrder.id());
        payment.setStatus(PaymentStatus.CREATED);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        orderRepository.save(order);
        paymentRepository.save(payment);
        return createResponse(payment);
    }

    @Transactional
    public VerifyPaymentResponse verifyPayment(String authenticatedEmail, VerifyPaymentRequest request) {
        razorpayProperties.requireApiCredentials();
        if (request == null || request.paymentId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment reference is required");
        }

        Payment payment = paymentRepository.findByIdForUpdate(request.paymentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment attempt not found"));
        verifyOwnership(payment.getOrder(), authenticatedEmail);
        if (payment.getProviderOrderId() == null || !payment.getProviderOrderId().equals(request.razorpayOrderId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Razorpay order does not match this payment attempt");
        }
        String signatureContent = request.razorpayOrderId() + "|" + request.razorpayPaymentId();
        if (!PaymentSignatureVerifier.isValid(
                signatureContent, request.razorpaySignature(), razorpayProperties.requireKeySecret()
        )) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Razorpay payment signature");
        }

        if (paymentLifecycleService.isCaptured(payment.getStatus())) {
            if (!request.razorpayPaymentId().equals(payment.getProviderPaymentId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment attempt was captured with another payment ID");
            }
            return verificationResponse(payment);
        }

        RazorpayGateway.RazorpayPayment providerPayment = razorpayGateway.fetchPayment(request.razorpayPaymentId());
        if (providerPayment == null || !request.razorpayPaymentId().equals(providerPayment.id())
                || !request.razorpayOrderId().equals(providerPayment.orderId())
                || providerPayment.amountPaise() != payment.getAmountPaise()
                || !CURRENCY.equals(providerPayment.currency())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Razorpay payment details do not match this order");
        }
        payment.setSignatureVerified(true);

        switch (providerPayment.status()) {
            case "captured" -> paymentLifecycleService.markCaptured(
                    payment, providerPayment.id(), captureTime(providerPayment)
            );
            case "authorized" -> paymentLifecycleService.markAuthorized(payment, providerPayment.id());
            case "failed" -> paymentLifecycleService.markFailed(
                    payment, providerPayment.id(), "PAYMENT_FAILED", "Razorpay reported payment failure"
            );
            default -> paymentLifecycleService.markPending(payment, providerPayment.id());
        }
        return verificationResponse(payment);
    }

    private LocalDateTime captureTime(RazorpayGateway.RazorpayPayment payment) {
        if (payment.capturedAt() != null) {
            return payment.capturedAt();
        }
        return LocalDateTime.now();
    }

    private CreatePaymentResponse createResponse(Payment payment) {
        return new CreatePaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getProviderOrderId(),
                payment.getAmountPaise(),
                payment.getCurrency(),
                razorpayProperties.requireKeyId(),
                payment.getStatus().name()
        );
    }

    private VerifyPaymentResponse verificationResponse(Payment payment) {
        return new VerifyPaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getProviderPaymentId(),
                payment.getStatus().name(),
                payment.getOrder().getStatus().name(),
                paymentLifecycleService.isCaptured(payment.getStatus())
        );
    }

    private boolean isInProgress(PaymentStatus status) {
        return status == PaymentStatus.CREATED || status == PaymentStatus.PENDING || status == PaymentStatus.AUTHORIZED;
    }

    private void verifyOwnership(Order order, String authenticatedEmail) {
        if (order.getUser() == null || authenticatedEmail == null
                || !order.getUser().getEmail().equalsIgnoreCase(authenticatedEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order does not belong to the authenticated user");
        }
        if (!Boolean.TRUE.equals(order.getUser().getActive())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User account is inactive");
        }
    }
}