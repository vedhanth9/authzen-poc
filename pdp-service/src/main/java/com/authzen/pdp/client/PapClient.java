package com.authzen.pdp.client;

import com.authzen.shared.dto.PolicyDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Component
public class PapClient {

    private static final Logger log = LoggerFactory.getLogger(PapClient.class);

    private final RestTemplate restTemplate;
    private final String papUrl;

    public PapClient(RestTemplate restTemplate, @Value("${pap.service.url}") String papUrl) {
        this.restTemplate = restTemplate;
        this.papUrl = papUrl;
    }

    public List<PolicyDto> getPolicies() {
        try {
            ResponseEntity<List<PolicyDto>> response = restTemplate.exchange(
                    papUrl + "/pap/policies", HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (Exception e) {
            log.warn("[PDP] PAP unavailable: {}", e.getMessage());
            throw new RuntimeException("PAP_UNAVAILABLE");
        }
    }
}
