package com.edustore.api.service;

import com.edustore.api.config.RazorpayProperties;
import com.edustore.api.entity.WebhookEvent;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RazorpayWebhookServiceTest {
    @Mock private WebhookEventStore webhookEventStore;
    @Mock private WebhookEventProcessor webhookEventProcessor;

    private RazorpayWebhookService webhookService;
    private final RazorpayProperties properties = new RazorpayProperties();

    @BeforeEach
    void setUp() {
        properties.setWebhookSecret("webhook-test-secret");
        webhookService = new RazorpayWebhookService(
                properties, new ObjectMapper(), webhookEventStore, webhookEventProcessor
        );
    }

    @Test
    void verifiesAndPersistsTheOriginalSignedRequestBytes() throws Exception {
        byte[] rawBody = "{ \"event\" : \"future.event\" }".getBytes(StandardCharsets.UTF_8);
        WebhookEvent event = new WebhookEvent();
        event.setId(12L);
        when(webhookEventStore.persist("evt_12", "future.event", new String(rawBody, StandardCharsets.UTF_8)))
                .thenReturn(event);

        webhookService.handle(rawBody, signature(rawBody), "evt_12");

        verify(webhookEventStore).persist(
                "evt_12", "future.event", new String(rawBody, StandardCharsets.UTF_8)
        );
        verify(webhookEventProcessor).process(12L);
    }

    @Test
    void rejectsInvalidWebhookSignatureBeforePersisting() {
        byte[] rawBody = "{\"event\":\"payment.captured\"}".getBytes(StandardCharsets.UTF_8);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> webhookService.handle(rawBody, "invalid", "evt_13"));

        assertEquals(400, exception.getStatusCode().value());
        verify(webhookEventStore, never()).persist(eq("evt_13"), eq("payment.captured"), eq(new String(rawBody, StandardCharsets.UTF_8)));
    }

    @Test
    void duplicateProviderEventIsLoadedAndProcessedIdempotently() {
        byte[] rawBody = "{\"event\":\"future.event\"}".getBytes(StandardCharsets.UTF_8);
        WebhookEvent existing = new WebhookEvent();
        existing.setId(14L);
        when(webhookEventStore.persist("evt_14", "future.event", new String(rawBody, StandardCharsets.UTF_8)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));
        when(webhookEventStore.findByProviderEventId("evt_14")).thenReturn(Optional.of(existing));

        webhookService.handle(rawBody, signatureUnchecked(rawBody), "evt_14");

        verify(webhookEventProcessor).process(14L);
    }

    private String signature(byte[] rawBody) throws Exception {
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(
                properties.getWebhookSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"
        ));
        return java.util.HexFormat.of().formatHex(mac.doFinal(rawBody));
    }

    private String signatureUnchecked(byte[] rawBody) {
        try {
            return signature(rawBody);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}