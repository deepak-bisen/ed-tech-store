package com.edustore.api.payment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class PaymentSignatureVerifier {
    private PaymentSignatureVerifier() {}

    public static boolean isValid(String content, String signature, String secret) {
        return content != null && isValid(content.getBytes(StandardCharsets.UTF_8), signature, secret);
    }

    public static boolean isValid(byte[] content, String signature, String secret) {
        if (content == null || signature == null || secret == null || secret.isBlank()) {
            return false;
        }
        try {
            byte[] supplied = HexFormat.of().parseHex(signature);
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(content);
            return MessageDigest.isEqual(expected, supplied);
        } catch (IllegalArgumentException ex) {
            return false;
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to verify payment signature", ex);
        }
    }
}