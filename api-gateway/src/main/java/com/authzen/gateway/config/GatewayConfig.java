package com.authzen.gateway.config;

import com.authzen.shared.logging.AuditLogger;
import com.authzen.shared.trat.TratService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class GatewayConfig {

    private static final Logger log = LoggerFactory.getLogger(GatewayConfig.class);
    private final TratService tratService;

    public GatewayConfig(TratService tratService) {
        this.tratService = tratService;
    }

    @PostConstruct
    public void init() {
        // TratService already generated RSA key pair via its own @PostConstruct
        // Gateway is the signing authority — no additional initialization needed
        AuditLogger.serviceStarted("API-GW", 8080);
        log.info("API Gateway started. JWKS available at /.well-known/trat-jwks");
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
                registry.addMapping("/**").allowedOrigins("*").allowedMethods("*").allowedHeaders("*");
            }
        };
    }
}
