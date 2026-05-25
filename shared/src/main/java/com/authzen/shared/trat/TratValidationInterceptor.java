package com.authzen.shared.trat;

import com.authzen.shared.logging.AuditLogger;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

public class TratValidationInterceptor implements HandlerInterceptor {

    private final TratService tratService;
    private final Set<String> allowedResources;
    private final String serviceName;

    public TratValidationInterceptor(TratService tratService, Set<String> allowedResources, String serviceName) {
        this.tratService = tratService;
        this.allowedResources = allowedResources;
        this.serviceName = serviceName;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("X-Transaction-Token");
        if (token == null || token.isBlank()) {
            AuditLogger.tratRejected(serviceName, "Missing X-Transaction-Token header", "N/A");
            sendError(response, 401, "Missing X-Transaction-Token header");
            return false;
        }

        TratClaims claims;
        try {
            claims = tratService.validateTrat(token);
        } catch (TratExpiredException e) {
            AuditLogger.tratExpired(serviceName, "TraT expired", "N/A");
            sendError(response, 401, "TraT expired");
            return false;
        } catch (TratValidationException e) {
            AuditLogger.tratRejected(serviceName, "Signature verification failed", "N/A");
            sendError(response, 401, "TraT signature invalid");
            return false;
        }

        if (!allowedResources.contains(claims.getOriginalResource())) {
            AuditLogger.tratRejected(serviceName,
                    "Resource mismatch: expected " + allowedResources + " got " + claims.getOriginalResource(),
                    claims.getTransactionId());
            sendError(response, 403, "TraT resource mismatch");
            return false;
        }

        AuditLogger.tratValid(serviceName, claims.getSubject(), claims.getTransactionId());
        request.setAttribute("tratClaims", claims);
        return true;
    }

    private void sendError(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
