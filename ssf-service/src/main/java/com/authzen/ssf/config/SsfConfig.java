package com.authzen.ssf.config;

import com.authzen.shared.logging.AuditLogger;
import com.authzen.ssf.model.ReceiverRegistration;
import com.authzen.ssf.store.ReceiverStore;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Instant;
import java.util.List;

@Configuration
public class SsfConfig {

    private final ReceiverStore receiverStore;

    @Value("${pdp.service.url}")
    private String pdpUrl;

    public SsfConfig(ReceiverStore receiverStore) {
        this.receiverStore = receiverStore;
    }

    @PostConstruct
    public void registerPdp() {
        ReceiverRegistration pdpReceiver = new ReceiverRegistration(
                "pdp-service",
                pdpUrl + "/pdp/caep/notify",
                List.of("*"),
                Instant.now().toEpochMilli());
        receiverStore.add(pdpReceiver);
        AuditLogger.serviceStarted("SSF", 8084);
    }

    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        return new RestTemplate(factory);
    }

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**").allowedOrigins("*").allowedMethods("*");
            }
        };
    }
}
