package com.authzen.gateway.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class OrderClient {

    private final RestTemplate restTemplate;
    private final String orderUrl;

    public OrderClient(RestTemplate restTemplate, @Value("${order.service.url}") String orderUrl) {
        this.restTemplate = restTemplate;
        this.orderUrl = orderUrl;
    }

    public ResponseEntity<Object> createOrder(Map<String, Object> body, String trat, String userId, String requestId) {
        HttpHeaders headers = buildHeaders(trat, userId, requestId);
        return restTemplate.postForEntity(orderUrl + "/orders", new HttpEntity<>(body, headers), Object.class);
    }

    public ResponseEntity<Object> getOrders(String trat, String userId, String requestId) {
        return restTemplate.exchange(orderUrl + "/orders", HttpMethod.GET,
                new HttpEntity<>(buildHeaders(trat, userId, requestId)), Object.class);
    }

    public ResponseEntity<Object> getOrder(String orderId, String trat, String userId, String requestId) {
        return restTemplate.exchange(orderUrl + "/orders/" + orderId, HttpMethod.GET,
                new HttpEntity<>(buildHeaders(trat, userId, requestId)), Object.class);
    }

    private HttpHeaders buildHeaders(String trat, String userId, String requestId) {
        HttpHeaders h = new HttpHeaders();
        h.set("X-Transaction-Token", trat);
        h.set("X-User-Id", userId);
        h.set("X-Request-Id", requestId);
        return h;
    }
}
