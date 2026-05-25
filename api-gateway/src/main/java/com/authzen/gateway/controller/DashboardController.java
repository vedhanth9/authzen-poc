package com.authzen.gateway.controller;

import com.authzen.gateway.store.RequestLogStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Controller
@CrossOrigin(origins = "*")
public class DashboardController {

    private final RestTemplate restTemplate;
    private final RequestLogStore requestLogStore;
    private final String pdpUrl;
    private final String ssfUrl;
    private final String papUrl;

    public DashboardController(RestTemplate restTemplate,
                                RequestLogStore requestLogStore,
                                @Value("${pdp.service.url}") String pdpUrl,
                                @Value("${ssf.service.url}") String ssfUrl,
                                @Value("${pap.service.url}") String papUrl) {
        this.restTemplate = restTemplate;
        this.requestLogStore = requestLogStore;
        this.pdpUrl = pdpUrl;
        this.ssfUrl = ssfUrl;
        this.papUrl = papUrl;
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "forward:/dashboard.html";
    }

    @GetMapping("/dashboard/data")
    @ResponseBody
    public Map<String, Object> dashboardData() {
        Map<String, Object> data = new LinkedHashMap<>();

        data.put("pdpDecisions", fetchList(pdpUrl + "/pdp/decisions"));
        data.put("caepEvents",   fetchList(ssfUrl + "/ssf/events"));
        data.put("activeSessions", fetchList(pdpUrl + "/pdp/sessions"));
        data.put("requestLog",   requestLogStore.getAll().stream().limit(20).toList());
        data.put("policies",     fetchList(papUrl + "/pap/policies"));

        return data;
    }

    private List<?> fetchList(String url) {
        try {
            ResponseEntity<List<Object>> response = restTemplate.exchange(
                    url, HttpMethod.GET, null, new ParameterizedTypeReference<>() {});
            List<Object> body = response.getBody();
            return body != null ? body : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
