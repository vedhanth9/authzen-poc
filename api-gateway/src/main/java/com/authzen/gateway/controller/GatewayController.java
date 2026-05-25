package com.authzen.gateway.controller;

import com.authzen.gateway.client.InventoryClient;
import com.authzen.gateway.client.OrderClient;
import com.authzen.gateway.client.PdpClient;
import com.authzen.gateway.client.SsfClient;
import com.authzen.gateway.model.GatewayRequestLog;
import com.authzen.gateway.store.RequestLogStore;
import com.authzen.shared.dto.*;
import com.authzen.shared.logging.AuditLogger;
import com.authzen.shared.trat.TratService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@CrossOrigin(origins = "*")
public class GatewayController {

    private final PdpClient pdpClient;
    private final SsfClient ssfClient;
    private final OrderClient orderClient;
    private final InventoryClient inventoryClient;
    private final TratService tratService;
    private final RequestLogStore requestLogStore;

    public GatewayController(PdpClient pdpClient, SsfClient ssfClient,
                              OrderClient orderClient, InventoryClient inventoryClient,
                              TratService tratService, RequestLogStore requestLogStore) {
        this.pdpClient = pdpClient;
        this.ssfClient = ssfClient;
        this.orderClient = orderClient;
        this.inventoryClient = inventoryClient;
        this.tratService = tratService;
        this.requestLogStore = requestLogStore;
    }

    // ── ORDER ENDPOINTS ──────────────────────────────────────────────────────

    @PostMapping("/gateway/orders")
    public ResponseEntity<Object> createOrder(
            @RequestHeader(value = "X-User-Id", defaultValue = "anonymous") String userId,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @RequestBody Map<String, Object> body) {

        if (sessionId == null || sessionId.isBlank()) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "No active session",
                    "message", "Create a session first via POST /gateway/admin/sessions",
                    "user", userId));
        }
        String requestId = UUID.randomUUID().toString();
        AuditLogger.requestReceived("API-GW", "POST", "/gateway/orders", userId);

        return enforceAndForward(userId, sessionId, requestId, "order", "create",
                () -> orderClient.createOrder(body, null, userId, requestId),
                (trat) -> orderClient.createOrder(body, trat, userId, requestId),
                "POST", "/gateway/orders");
    }

    @GetMapping("/gateway/orders")
    public ResponseEntity<Object> listOrders(
            @RequestHeader(value = "X-User-Id", defaultValue = "anonymous") String userId,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "No active session",
                    "message", "Create a session first via POST /gateway/admin/sessions",
                    "user", userId));
        }
        String requestId = UUID.randomUUID().toString();
        AuditLogger.requestReceived("API-GW", "GET", "/gateway/orders", userId);

        return enforceAndForward(userId, sessionId, requestId, "order", "read",
                null,
                (trat) -> orderClient.getOrders(trat, userId, requestId),
                "GET", "/gateway/orders");
    }

    @GetMapping("/gateway/orders/{orderId}")
    public ResponseEntity<Object> getOrder(
            @PathVariable String orderId,
            @RequestHeader(value = "X-User-Id", defaultValue = "anonymous") String userId,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "No active session",
                    "message", "Create a session first via POST /gateway/admin/sessions",
                    "user", userId));
        }
        String requestId = UUID.randomUUID().toString();
        AuditLogger.requestReceived("API-GW", "GET", "/gateway/orders/" + orderId, userId);

        return enforceAndForward(userId, sessionId, requestId, "order", "read",
                null,
                (trat) -> orderClient.getOrder(orderId, trat, userId, requestId),
                "GET", "/gateway/orders/" + orderId);
    }

    @GetMapping("/gateway/inventory/{itemId}")
    public ResponseEntity<Object> getInventoryItem(
            @PathVariable String itemId,
            @RequestHeader(value = "X-User-Id", defaultValue = "anonymous") String userId,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "No active session",
                    "message", "Create a session first via POST /gateway/admin/sessions",
                    "user", userId));
        }
        String requestId = UUID.randomUUID().toString();
        AuditLogger.requestReceived("API-GW", "GET", "/gateway/inventory/" + itemId, userId);

        return enforceAndForward(userId, sessionId, requestId, "inventory", "read",
                null,
                (trat) -> inventoryClient.getItem(itemId, trat, userId, requestId),
                "GET", "/gateway/inventory/" + itemId);
    }

    @PostMapping("/gateway/inventory/{itemId}/reserve")
    public ResponseEntity<Object> reserveInventory(
            @PathVariable String itemId,
            @RequestHeader(value = "X-User-Id", defaultValue = "anonymous") String userId,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @RequestBody Map<String, Object> body) {

        if (sessionId == null || sessionId.isBlank()) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "No active session",
                    "message", "Create a session first via POST /gateway/admin/sessions",
                    "user", userId));
        }
        String requestId = UUID.randomUUID().toString();
        AuditLogger.requestReceived("API-GW", "POST", "/gateway/inventory/" + itemId + "/reserve", userId);

        return enforceAndForward(userId, sessionId, requestId, "inventory", "reserve",
                null,
                (trat) -> inventoryClient.reserveItem(itemId, body, trat, userId, requestId),
                "POST", "/gateway/inventory/" + itemId + "/reserve");
    }

    // ── ADMIN ENDPOINTS ───────────────────────────────────────────────────────

    @PostMapping("/gateway/admin/sessions")
    public ResponseEntity<Map<String, String>> createSession(@RequestBody Map<String, String> body) {
        String userId = body.get("userId");
        String sessionId = UUID.randomUUID().toString();
        pdpClient.registerSession(sessionId, userId);
        return ResponseEntity.ok(Map.of("sessionId", sessionId, "userId", userId));
    }

    @PostMapping("/gateway/admin/revoke")
    public ResponseEntity<Map<String, String>> revokeSession(@RequestBody Map<String, String> body) {
        String userId = body.get("userId");
        String reason = body.getOrDefault("reason", "Admin revocation");
        CaepEventDto event = new CaepEventDto("session-revoked", userId, null, reason,
                Instant.now().toEpochMilli(), null);
        AuditLogger.caepEvent("API-GW", event);
        ssfClient.publishEvent(event);
        return ResponseEntity.ok(Map.of("message", "Revocation event fired for user: " + userId));
    }

    @GetMapping("/gateway/requests")
    public List<GatewayRequestLog> getRequests() {
        return requestLogStore.getAll();
    }

    @GetMapping("/gateway/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "api-gateway");
    }

    // ── CORE PEP LOGIC ────────────────────────────────────────────────────────

    @FunctionalInterface
    interface ForwardFn {
        ResponseEntity<Object> forward(String trat);
    }

    private ResponseEntity<Object> enforceAndForward(
            String userId, String sessionId, String requestId,
            String resourceType, String action,
            Runnable unused,
            ForwardFn forwardFn,
            String method, String path) {

        long start = System.currentTimeMillis();
        GatewayRequestLog logEntry = new GatewayRequestLog();
        logEntry.setRequestId(requestId);
        logEntry.setMethod(method);
        logEntry.setPath(path);
        logEntry.setUserId(userId);
        logEntry.setSessionId(sessionId);
        logEntry.setTimestamp(Instant.now().toEpochMilli());

        // Call PDP
        AuthZenRequest authRequest = new AuthZenRequest(
                new SubjectDto(userId, "user"),
                new ResourceDto("*", resourceType),
                new ActionDto(action),
                Map.of("sessionId", sessionId));

        AuthZenResponse pdpResponse;
        try {
            pdpResponse = pdpClient.evaluate(authRequest);
        } catch (Exception e) {
            logEntry.setResponseStatus(503);
            logEntry.setLatencyMs(System.currentTimeMillis() - start);
            requestLogStore.add(logEntry);
            return ResponseEntity.status(503).body(Map.of("error", "PDP unavailable", "service", "api-gateway"));
        }

        String decisionId = pdpResponse.getContext() != null
                ? String.valueOf(pdpResponse.getContext().getOrDefault("decisionId", ""))
                : "";
        logEntry.setPdpDecision(pdpResponse.getDecision().toUpperCase());
        logEntry.setPdpDecisionId(decisionId);

        if (!"allow".equalsIgnoreCase(pdpResponse.getDecision())) {
            String reason = pdpResponse.getContext() != null
                    ? String.valueOf(pdpResponse.getContext().getOrDefault("reason", "Access denied")) : "Access denied";

            boolean alreadyRevoked = reason.startsWith("Session revoked");
            boolean infraError = reason.contains("unavailable") || reason.contains("Unknown subject")
                    || reason.startsWith("No active session") || reason.startsWith("No session");
            boolean sessionPresent = sessionId != null && !sessionId.isBlank();

            if (sessionPresent && !alreadyRevoked && !infraError) {
                String revokeReason = "Auto-revoked: unauthorized access attempt on " + action + " " + resourceType;
                CaepEventDto revokeEvent = new CaepEventDto(
                        "session-revoked", userId, sessionId, revokeReason,
                        Instant.now().toEpochMilli(), null);
                AuditLogger.caepEvent("API-GW", revokeEvent);
                ssfClient.publishEvent(revokeEvent);
                AuditLogger.sessionRevoked("API-GW", userId, sessionId);
            }

            AuditLogger.requestBlocked("API-GW", userId, 403, reason);
            logEntry.setResponseStatus(403);
            logEntry.setLatencyMs(System.currentTimeMillis() - start);
            requestLogStore.add(logEntry);

            Map<String, Object> errorBody = new java.util.LinkedHashMap<>();
            errorBody.put("error", "Access denied");
            errorBody.put("reason", reason);
            errorBody.put("user", userId);
            errorBody.put("requestedAction", action + " " + resourceType);
            if (sessionPresent && !alreadyRevoked && !infraError) {
                errorBody.put("sessionRevoked", true);
                errorBody.put("message", "Session has been revoked due to unauthorized access. Create a new session to continue.");
            }
            return ResponseEntity.status(403).body(errorBody);
        }

        // Mint TraT
        TratDto trat = tratService.mintTrat(userId, resourceType, action, decisionId);
        AuditLogger.tratIssued("API-GW", userId, trat.getTransactionId(), 90);
        logEntry.setTratToken(trat.getToken().substring(0, Math.min(20, trat.getToken().length())) + "...");

        // Forward to downstream
        try {
            ResponseEntity<Object> downstreamResponse = forwardFn.forward(trat.getToken());
            int status = downstreamResponse.getStatusCode().value();
            logEntry.setResponseStatus(status);
            logEntry.setLatencyMs(System.currentTimeMillis() - start);
            requestLogStore.add(logEntry);
            AuditLogger.requestForwarded("API-GW", userId, status, logEntry.getLatencyMs());
            return ResponseEntity.status(status).body(downstreamResponse.getBody());
        } catch (Exception e) {
            logEntry.setResponseStatus(502);
            logEntry.setLatencyMs(System.currentTimeMillis() - start);
            requestLogStore.add(logEntry);
            return ResponseEntity.status(502).body(Map.of("error", "Downstream service error: " + e.getMessage()));
        }
    }
}
