package com.edustore.api.service;

import com.edustore.api.entity.Order;
import com.edustore.api.entity.Payment;
import com.edustore.api.entity.WebhookEvent;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.repository.PaymentRepository;
import com.edustore.api.repository.WebhookEventRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebhookEventProcessorTest {
    @Mock private WebhookEventRepository webhookEventRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private PaymentLifecycleService paymentLifecycleService;
    private WebhookEventProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new WebhookEventProcessor(
                webhookEventRepository, paymentRepository, paymentLifecycleService,
                new WebhookEventStore(webhookEventRepository), new ObjectMapper()
        );
    }

    @Test
    void capturedEventMatchesAmountAndProviderOrderBeforeApplyingCapture() {
        String payload = """
                {"event":"payment.captured","created_at":1772703000,"payload":{"payment":{"entity":{
                  "id":"pay_test1","order_id":"order_test1","status":"captured","amount":2500,"currency":"INR"
                }}}}
                """;
        WebhookEvent event = event("payment.captured", payload);
        Payment payment = payment();
        when(webhookEventRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(event));
        when(paymentRepository.findByProviderOrderIdForUpdate("order_test1")).thenReturn(Optional.of(payment));

        processor.process(9L);

        verify(paymentLifecycleService).markCaptured(
                payment, "pay_test1", LocalDateTime.ofInstant(Instant.ofEpochSecond(1772703000), ZoneId.systemDefault())
        );
        assertEquals(true, event.getProcessed());
        verify(webhookEventRepository).save(event);
    }

    @Test
    void failedEventPersistsProviderFailureDetailsAndUnknownEventIsAcknowledged() {
        String payload = """
                {"event":"payment.failed","payload":{"payment":{"entity":{
                  "id":"pay_test1","order_id":"order_test1","amount":2500,"currency":"INR",
                  "error_code":"BAD_REQUEST_ERROR","error_description":"Payment declined"
                }}}}
                """;
        WebhookEvent event = event("payment.failed", payload);
        Payment payment = payment();
        when(webhookEventRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(event));
        when(paymentRepository.findByProviderOrderIdForUpdate("order_test1")).thenReturn(Optional.of(payment));

        processor.process(9L);

        verify(paymentLifecycleService).markFailed(payment, "pay_test1", "BAD_REQUEST_ERROR", "Payment declined");
        assertEquals(true, event.getProcessed());

        WebhookEvent unknown = event("subscription.paused", "{\"event\":\"subscription.paused\"}");
        when(webhookEventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(unknown));
        processor.process(10L);
        assertEquals(true, unknown.getProcessed());
        verify(paymentRepository, never()).findByProviderOrderIdForUpdate("unrelated");
    }

    @Test
    void orderPaidEventConfirmsTheFullServerExpectedAmount() {
        String payload = """
                {"event":"order.paid","created_at":1772703000,"payload":{"order":{"entity":{
                  "id":"order_test1","status":"paid","amount":2500,"amount_paid":2500,"currency":"INR"
                }},"payment":{"entity":{"id":"pay_test1","order_id":"order_test1"}}}}
                """;
        WebhookEvent event = event("order.paid", payload);
        Payment payment = payment();
        when(webhookEventRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(event));
        when(paymentRepository.findByProviderOrderIdForUpdate("order_test1")).thenReturn(Optional.of(payment));

        processor.process(9L);

        verify(paymentLifecycleService).markCaptured(
                payment, "pay_test1", LocalDateTime.ofInstant(Instant.ofEpochSecond(1772703000), ZoneId.systemDefault())
        );
        assertEquals(true, event.getProcessed());
    }

    @Test
    void previouslyProcessedEventIsNotAppliedAgain() {
        WebhookEvent event = event("payment.captured", "{}");
        event.setProcessed(true);
        when(webhookEventRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(event));

        processor.process(9L);

        verify(paymentRepository, never()).findByProviderOrderIdForUpdate("order_test1");
        verify(webhookEventRepository, never()).save(event);
    }

    private WebhookEvent event(String type, String payload) {
        WebhookEvent event = new WebhookEvent();
        event.setId(9L);
        event.setEventType(type);
        event.setPayload(payload);
        event.setProcessed(false);
        return event;
    }

    private Payment payment() {
        Payment payment = new Payment();
        payment.setId(7L);
        Order order = new Order();
        order.setId(5L);
        payment.setOrder(order);
        payment.setProviderOrderId("order_test1");
        payment.setAmountPaise(2500L);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.PENDING);
        return payment;
    }
}