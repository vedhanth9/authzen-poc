package com.authzen.gateway.client;

import com.authzen.shared.dto.AuthZenRequest;
import com.authzen.shared.dto.AuthZenResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class PdpClient {

    private final RestTemplate restTemplate;
    private final String pdpUrl;

    public PdpClient(RestTemplate restTemplate, @Value("${pdp.service.url}") String pdpUrl) {
        this.restTemplate = restTemplate;
        this.pdpUrl = pdpUrl;
    }

    public AuthZenResponse evaluate(AuthZenRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return restTemplate.postForObject(pdpUrl + "/pdp/access/v1/evaluation",
                new HttpEntity<>(request, headers), AuthZenResponse.class);
    }

    public void registerSession(String sessionId, String userId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        restTemplate.postForObject(pdpUrl + "/pdp/sessions",
                new HttpEntity<>(Map.of("sessionId", sessionId, "userId", userId), headers), Object.class);
    }
}
