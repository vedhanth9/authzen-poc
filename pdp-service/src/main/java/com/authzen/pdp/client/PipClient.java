package com.authzen.pdp.client;

import com.authzen.shared.dto.UserAttributesDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Component
public class PipClient {

    private static final Logger log = LoggerFactory.getLogger(PipClient.class);

    private final RestTemplate restTemplate;
    private final String pipUrl;

    public PipClient(RestTemplate restTemplate, @Value("${pip.service.url}") String pipUrl) {
        this.restTemplate = restTemplate;
        this.pipUrl = pipUrl;
    }

    public UserAttributesDto getUser(String userId) {
        try {
            ResponseEntity<UserAttributesDto> response = restTemplate.getForEntity(
                    pipUrl + "/pip/users/" + userId, UserAttributesDto.class);
            return response.getBody();
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (Exception e) {
            log.warn("[PDP] PIP unavailable: {}", e.getMessage());
            throw new RuntimeException("PIP_UNAVAILABLE");
        }
    }
}
