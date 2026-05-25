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
public class InventoryClient {

    private final RestTemplate restTemplate;
    private final String inventoryUrl;

    public InventoryClient(RestTemplate restTemplate, @Value("${inventory.service.url}") String inventoryUrl) {
        this.restTemplate = restTemplate;
        this.inventoryUrl = inventoryUrl;
    }

    public ResponseEntity<Object> getItem(String itemId, String trat, String userId, String requestId) {
        return restTemplate.exchange(inventoryUrl + "/inventory/" + itemId, HttpMethod.GET,
                new HttpEntity<>(buildHeaders(trat, userId, requestId)), Object.class);
    }

    public ResponseEntity<Object> reserveItem(String itemId, Map<String, Object> body,
                                               String trat, String userId, String requestId) {
        HttpHeaders headers = buildHeaders(trat, userId, requestId);
        headers.set("Content-Type", "application/json");
        return restTemplate.postForEntity(inventoryUrl + "/inventory/" + itemId + "/reserve",
                new HttpEntity<>(body, headers), Object.class);
    }

    private HttpHeaders buildHeaders(String trat, String userId, String requestId) {
        HttpHeaders h = new HttpHeaders();
        h.set("X-Transaction-Token", trat);
        h.set("X-User-Id", userId);
        h.set("X-Request-Id", requestId);
        return h;
    }
}
