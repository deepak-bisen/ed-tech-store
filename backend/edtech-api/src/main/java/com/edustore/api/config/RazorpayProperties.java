package com.edustore.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@ConfigurationProperties(prefix = "razorpay")
public class RazorpayProperties {
    private String keyId = "";
    private String keySecret = "";
    private String webhookSecret = "";

    public String getKeyId() {
        return keyId;
    }

    public void setKeyId(String keyId) {
        this.keyId = keyId;
    }

    public String getKeySecret() {
        return keySecret;
    }

    public void setKeySecret(String keySecret) {
        this.keySecret = keySecret;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }

    public String requireKeyId() {
        if (keyId == null || keyId.isBlank()) {
            throw configurationError();
        }
        return keyId;
    }

    public String requireKeySecret() {
        if (keySecret == null || keySecret.isBlank()) {
            throw configurationError();
        }
        return keySecret;
    }

    public String requireWebhookSecret() {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw configurationError();
        }
        return webhookSecret;
    }

    public void requireApiCredentials() {
        requireKeyId();
        requireKeySecret();
    }

    private ResponseStatusException configurationError() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Razorpay payment configuration is incomplete"
        );
    }
}