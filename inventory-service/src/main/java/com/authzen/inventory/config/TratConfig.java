package com.authzen.inventory.config;

import com.authzen.shared.trat.TratService;
import com.authzen.shared.trat.TratValidationInterceptor;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Set;

@Configuration
public class TratConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(TratConfig.class);

    private final TratService tratService;
    private final String gatewayUrl;

    public TratConfig(TratService tratService, @Value("${gateway.url}") String gatewayUrl) {
        this.tratService = tratService;
        this.gatewayUrl = gatewayUrl;
    }

    @PostConstruct
    public void loadJwks() {
        RestTemplate rt = new RestTemplate(createFactory());
        int maxRetries = 5;
        for (int i = 1; i <= maxRetries; i++) {
            try {
                String jwks = rt.getForObject(gatewayUrl + "/.well-known/trat-jwks", String.class);
                tratService.loadPublicKeyFromJwks(jwks);
                log.info("[INVENTORY] JWKS loaded from gateway on attempt {}", i);
                return;
            } catch (Exception e) {
                log.warn("[INVENTORY] JWKS fetch attempt {}/{} failed: {}", i, maxRetries, e.getMessage());
                if (i < maxRetries) {
                    try { Thread.sleep(2000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                }
            }
        }
        throw new RuntimeException("Could not fetch JWKS from gateway after " + maxRetries + " attempts");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(
                new TratValidationInterceptor(tratService, Set.of("order", "inventory"), "INVENTORY"))
                .addPathPatterns("/inventory/**")
                .excludePathPatterns("/health", "/actuator/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**").allowedOrigins("*").allowedMethods("*");
    }

    private SimpleClientHttpRequestFactory createFactory() {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(5000);
        return f;
    }
}
