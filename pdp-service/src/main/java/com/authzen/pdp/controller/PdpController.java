package com.authzen.pdp.controller;

import com.authzen.pdp.model.DecisionLogEntry;
import com.authzen.pdp.model.SessionState;
import com.authzen.pdp.service.PolicyEvaluationService;
import com.authzen.pdp.store.DecisionLog;
import com.authzen.pdp.store.SessionStore;
import com.authzen.shared.dto.AuthZenRequest;
import com.authzen.shared.dto.AuthZenResponse;
import com.authzen.shared.dto.CaepEventDto;
import com.authzen.shared.logging.AuditLogger;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@CrossOrigin(origins = "*")
public class PdpController {

    private final PolicyEvaluationService evaluationService;
    private final SessionStore sessionStore;
    private final DecisionLog decisionLog;

    public PdpController(PolicyEvaluationService evaluationService,
                         SessionStore sessionStore, DecisionLog decisionLog) {
        this.evaluationService = evaluationService;
        this.sessionStore = sessionStore;
        this.decisionLog = decisionLog;
    }

    @PostMapping("/pdp/access/v1/evaluation")
    public AuthZenResponse evaluate(@RequestBody AuthZenRequest request) {
        return evaluationService.evaluate(request);
    }

    @PostMapping("/pdp/sessions")
    public ResponseEntity<SessionState> registerSession(@RequestBody Map<String, String> body) {
        String userId = body.get("userId");
        String sessionId = body.getOrDefault("sessionId", UUID.randomUUID().toString());
        sessionStore.register(sessionId, userId);
        AuditLogger.sessionActive("PDP", userId, sessionId);
        SessionState state = sessionStore.get(sessionId).orElseThrow();
        return ResponseEntity.status(201).body(state);
    }

    @GetMapping("/pdp/sessions/{sessionId}")
    public ResponseEntity<SessionState> getSession(@PathVariable String sessionId) {
        return sessionStore.get(sessionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/pdp/sessions/{sessionId}/revoke")
    public ResponseEntity<Map<String, String>> revokeSession(
            @PathVariable String sessionId,
            @RequestBody Map<String, String> body) {
        String reason = body.getOrDefault("reason", "Manual revocation");
        sessionStore.revoke(sessionId, reason);
        sessionStore.get(sessionId).ifPresent(s ->
                AuditLogger.sessionRevoked("PDP", s.getUserId(), sessionId));
        return ResponseEntity.ok(Map.of("message", "Session revoked", "sessionId", sessionId));
    }

    @PostMapping("/pdp/caep/notify")
    public ResponseEntity<Map<String, String>> caepNotify(@RequestBody CaepEventDto event) {
        AuditLogger.caepEvent("PDP", event);
        switch (event.getEventType()) {
            case "session-revoked" -> {
                List<SessionState> sessions = sessionStore.getByUserId(event.getSubjectId());
                for (SessionState s : sessions) {
                    sessionStore.revoke(s.getSessionId(), event.getReason());
                    AuditLogger.sessionRevoked("PDP", event.getSubjectId(), s.getSessionId());
                }
            }
            case "token-claims-change", "device-compliance-change", "credential-change" -> {
                // mark for re-fetch on next request (no local cache in POC)
            }
        }
        return ResponseEntity.ok(Map.of("status", "processed", "eventType", event.getEventType()));
    }

    @GetMapping("/pdp/decisions")
    public List<DecisionLogEntry> getDecisions() {
        return decisionLog.getAll();
    }

    @GetMapping("/pdp/sessions")
    public List<SessionState> getAllSessions() {
        return sessionStore.getAll();
    }

    @GetMapping("/pdp/health")
    public Map<String, Object> health() {
        long decisionsToday = decisionLog.getAll().size();
        long activeSessions = sessionStore.getAll().stream().filter(s -> !s.isRevoked()).count();
        return Map.of("status", "UP", "service", "pdp-service",
                "activeSessions", activeSessions, "decisionsToday", decisionsToday);
    }
}
