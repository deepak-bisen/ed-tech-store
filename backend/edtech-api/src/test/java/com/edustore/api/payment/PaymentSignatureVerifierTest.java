package com.edustore.api.payment;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentSignatureVerifierTest {
    @Test
    void acceptsValidSignatureForRawBytes() throws Exception {
        byte[] rawBody = "{ \"event\" : \"payment.captured\" }".getBytes(StandardCharsets.UTF_8);
        String signature = signature(rawBody, "webhook-test-secret");

        assertTrue(PaymentSignatureVerifier.isValid(rawBody, signature, "webhook-test-secret"));
    }

    @Test
    void rejectsModifiedBodyInvalidHexAndWrongSecret() throws Exception {
        byte[] rawBody = "raw-event".getBytes(StandardCharsets.UTF_8);
        String signature = signature(rawBody, "webhook-test-secret");

        assertFalse(PaymentSignatureVerifier.isValid("changed-event", signature, "webhook-test-secret"));
        assertFalse(PaymentSignatureVerifier.isValid(rawBody, "not-hex", "webhook-test-secret"));
        assertFalse(PaymentSignatureVerifier.isValid(rawBody, signature, "different-secret"));
    }

    private String signature(byte[] content, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(content));
    }
}