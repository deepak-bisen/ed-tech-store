package com.edustore.api.service;

import com.edustore.api.entity.WebhookEvent;
import com.edustore.api.repository.WebhookEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class WebhookEventStore {
    private final WebhookEventRepository webhookEventRepository;

    public WebhookEventStore(WebhookEventRepository webhookEventRepository) {
        this.webhookEventRepository = webhookEventRepository;
    }

    @Transactional
    public WebhookEvent persist(String eventId, String eventType, String rawPayload) {
        WebhookEvent event = new WebhookEvent();
        event.setProviderEventId(eventId);
        event.setEventType(eventType);
        event.setPayload(rawPayload);
        event.setProcessed(false);
        return webhookEventRepository.saveAndFlush(event);
    }

    @Transactional(readOnly = true)
    public Optional<WebhookEvent> findByProviderEventId(String eventId) {
        return webhookEventRepository.findByProviderAndProviderEventId("RAZORPAY", eventId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordProcessingFailure(Long eventId, RuntimeException failure) {
        webhookEventRepository.findById(eventId).ifPresent(event -> {
            event.setProcessed(false);
            event.setProcessedAt(null);
            event.setProcessingError("PROCESSING_FAILED: " + failure.getClass().getSimpleName());
            webhookEventRepository.save(event);
        });
    }

    public void markProcessed(WebhookEvent event) {
        event.setProcessed(true);
        event.setProcessingError(null);
        event.setProcessedAt(LocalDateTime.now());
    }
}