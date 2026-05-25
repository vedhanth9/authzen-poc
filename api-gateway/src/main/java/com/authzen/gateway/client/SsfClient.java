package com.authzen.gateway.client;

import com.authzen.shared.dto.CaepEventDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class SsfClient {

    private final RestTemplate restTemplate;
    private final String ssfUrl;

    public SsfClient(RestTemplate restTemplate, @Value("${ssf.service.url}") String ssfUrl) {
        this.restTemplate = restTemplate;
        this.ssfUrl = ssfUrl;
    }

    public void publishEvent(CaepEventDto event) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        restTemplate.postForObject(ssfUrl + "/ssf/events", new HttpEntity<>(event, headers), Object.class);
    }
}
