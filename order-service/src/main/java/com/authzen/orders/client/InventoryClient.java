package com.authzen.orders.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class InventoryClient {

    private final RestTemplate restTemplate;
    private final String inventoryUrl;

    public InventoryClient(@Value("${inventory.service.url}") String inventoryUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.restTemplate = new RestTemplate(factory);
        this.inventoryUrl = inventoryUrl;
    }

    public ResponseEntity<Object> reserve(String itemId, int quantity, String trat, String requestId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Transaction-Token", trat);
        headers.set("X-Request-Id", requestId);
        headers.set("Content-Type", "application/json");
        return restTemplate.postForEntity(
                inventoryUrl + "/inventory/" + itemId + "/reserve",
                new HttpEntity<>(Map.of("quantity", quantity), headers),
                Object.class);
    }
}
