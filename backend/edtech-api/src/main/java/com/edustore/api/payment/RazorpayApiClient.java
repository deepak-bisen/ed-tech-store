package com.edustore.api.payment;

import com.edustore.api.config.RazorpayProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Map;

@Component
public class RazorpayApiClient implements RazorpayGateway {
    private static final String API_BASE_URL = "https://api.razorpay.com/v1";

    private final RazorpayProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public RazorpayApiClient(RazorpayProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public RazorpayOrder createOrder(long amountPaise, String currency, String receipt) {
        Map<String, Object> requestBody = Map.of(
                "amount", amountPaise,
                "currency", currency,
                "receipt", receipt
        );
        JsonNode response = send("POST", "/orders", requestBody);
        String id = text(response, "id");
        long amount = number(response, "amount");
        String responseCurrency = text(response, "currency");
        if (id == null || amount < 0 || responseCurrency == null) {
            throw new IllegalStateException("Razorpay returned an incomplete order response");
        }
        return new RazorpayOrder(id, amount, responseCurrency);
    }

    @Override
    public RazorpayPayment fetchPayment(String paymentId) {
        if (paymentId == null || !paymentId.matches("pay_[A-Za-z0-9]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Razorpay payment ID");
        }
        JsonNode response = send("GET", "/payments/" + paymentId, null);
        String id = text(response, "id");
        String orderId = text(response, "order_id");
        String status = text(response, "status");
        long amount = number(response, "amount");
        String currency = text(response, "currency");
        if (id == null || status == null || amount < 0 || currency == null) {
            throw new IllegalStateException("Razorpay returned an incomplete payment response");
        }
        return new RazorpayPayment(
                id,
                orderId,
                status,
                amount,
                currency,
                epochSeconds(response, "created_at"),
                epochSeconds(response, "captured_at")
        );
    }

    private JsonNode send(String method, String path, Map<String, Object> requestBody) {
        properties.requireApiCredentials();
        try {
            String credential = properties.getKeyId() + ":" + properties.requireKeySecret();
            String authorization = Base64.getEncoder().encodeToString(credential.getBytes(StandardCharsets.UTF_8));
            HttpRequest.Builder request = HttpRequest.newBuilder()
                    .uri(URI.create(API_BASE_URL + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Basic " + authorization)
                    .header("Accept", "application/json");
            if (requestBody == null) {
                request.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                request.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)));
            }
            HttpResponse<String> response = httpClient.send(
                    request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Razorpay API request failed with HTTP " + response.statusCode());
            }
            try {
                return objectMapper.readTree(response.body());
            } catch (RuntimeException ex) {
                throw new IllegalStateException("Razorpay returned an invalid response", ex);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Razorpay API request failed", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Razorpay API request was interrupted", ex);
        }
    }

    private String text(JsonNode node, String name) {
        JsonNode value = node.get(name);
        return value == null || value.isNull() ? null : value.asText();
    }

    private long number(JsonNode node, String name) {
        JsonNode value = node.get(name);
        return value == null || !value.canConvertToLong() ? -1 : value.asLong();
    }

    private LocalDateTime epochSeconds(JsonNode node, String name) {
        long seconds = number(node, name);
        return seconds < 0 ? null : LocalDateTime.ofInstant(Instant.ofEpochSecond(seconds), ZoneId.systemDefault());
    }
}