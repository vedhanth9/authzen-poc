package com.authzen.pdp.service;

import com.authzen.shared.dto.PolicyDto;
import com.authzen.pdp.client.PapClient;
import com.authzen.pdp.client.PipClient;
import com.authzen.pdp.model.DecisionLogEntry;
import com.authzen.pdp.store.DecisionLog;
import com.authzen.pdp.store.SessionStore;
import com.authzen.shared.dto.AuthZenRequest;
import com.authzen.shared.dto.AuthZenResponse;
import com.authzen.shared.dto.UserAttributesDto;
import com.authzen.shared.logging.AuditLogger;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class PolicyEvaluationService {

    private final PipClient pipClient;
    private final PapClient papClient;
    private final SessionStore sessionStore;
    private final DecisionLog decisionLog;

    public PolicyEvaluationService(PipClient pipClient, PapClient papClient,
                                   SessionStore sessionStore, DecisionLog decisionLog) {
        this.pipClient = pipClient;
        this.papClient = papClient;
        this.sessionStore = sessionStore;
        this.decisionLog = decisionLog;
    }

    public AuthZenResponse evaluate(AuthZenRequest request) {
        String userId = request.getSubject().getId();
        String resource = request.getResource().getType();
        String action = request.getAction().getName();
        String decisionId = UUID.randomUUID().toString();
        String txnId = UUID.randomUUID().toString();

        MDC.put("txn", txnId);
        try {
            // Step 1: Check session store for revocation
            String sessionId = null;
            if (request.getContext() != null) {
                Object sid = request.getContext().get("sessionId");
                if (sid != null) sessionId = sid.toString();
            }
            if (sessionId != null) {
                Optional<com.authzen.pdp.model.SessionState> session = sessionStore.get(sessionId);
                if (session.isEmpty()) {
                    return deny(decisionId, txnId, userId, resource, action,
                            "No active session. Create a session first.", "NO_SESSION", decisionLog);
                }
                if (session.get().isRevoked()) {
                    String reason = "Session revoked: " + session.get().getRevokedReason();
                    return deny(decisionId, txnId, userId, resource, action, reason, "SESSION_REVOKED", decisionLog);
                }
            } else {
                return deny(decisionId, txnId, userId, resource, action,
                        "No session provided.", "NO_SESSION", decisionLog);
            }

            // Step 2: Fetch user from PIP
            UserAttributesDto user;
            try {
                user = pipClient.getUser(userId);
            } catch (RuntimeException e) {
                return deny(decisionId, txnId, userId, resource, action,
                        "Cannot verify subject — PIP unavailable", "NO_POLICY", decisionLog);
            }
            if (user == null) {
                return deny(decisionId, txnId, userId, resource, action,
                        "Unknown subject", "NO_POLICY", decisionLog);
            }

            String effectiveRole = user.isActive() ? user.getRole() : "INACTIVE";

            // Step 3: Fetch policies from PAP
            List<PolicyDto> policies;
            try {
                policies = papClient.getPolicies();
            } catch (RuntimeException e) {
                return deny(decisionId, txnId, userId, resource, action,
                        "Cannot load policies — PAP unavailable", "NO_POLICY", decisionLog);
            }

            // Step 4: Evaluate policies (sorted by priority DESC — specific rules first, P000 fallback last)
            String firstAllow = null;
            for (PolicyDto policy : policies) {
                if (!policy.isActive()) continue;
                if (matches(policy, effectiveRole, resource, action)) {
                    if ("DENY".equalsIgnoreCase(policy.getEffect())) {
                        String reason = effectiveRole.equals("INACTIVE")
                                ? "User account is inactive"
                                : "Policy " + policy.getId() + " denies access";
                        AuditLogger.pdpDeny("PDP", userId, resource, action, reason, txnId);
                        return buildResponse("deny", decisionId, txnId, reason, policy.getId(), userId, effectiveRole);
                    } else if ("ALLOW".equalsIgnoreCase(policy.getEffect()) && firstAllow == null) {
                        firstAllow = policy.getId();
                        break; // first applicable wins (DESC sort) — stop evaluating lower-priority policies
                    }
                }
            }

            if (firstAllow != null) {
                AuditLogger.pdpAllow("PDP", userId, resource, action, firstAllow, txnId);
                logDecision(decisionLog, decisionId, txnId, userId, resource, action, "ALLOW", firstAllow, "Policy match", Instant.now().toEpochMilli());
                return buildResponse("allow", decisionId, txnId, "Access granted", firstAllow, userId, effectiveRole);
            }

            return deny(decisionId, txnId, userId, resource, action, "No policy grants access", "P000", decisionLog);

        } finally {
            MDC.clear();
        }
    }

    private boolean matches(PolicyDto policy, String role, String resource, String action) {
        boolean roleMatch = "ANY".equalsIgnoreCase(policy.getSubjectRole())
                || policy.getSubjectRole().equalsIgnoreCase(role);
        boolean resMatch = "*".equals(policy.getResourceType())
                || policy.getResourceType().equalsIgnoreCase(resource);
        boolean actMatch = "*".equals(policy.getAction())
                || policy.getAction().equalsIgnoreCase(action)
                || Arrays.asList(policy.getAction().split(",")).contains(action);
        return roleMatch && resMatch && actMatch;
    }

    private AuthZenResponse deny(String decisionId, String txnId, String userId,
                                  String resource, String action, String reason,
                                  String matchedPolicy, DecisionLog log) {
        AuditLogger.pdpDeny("PDP", userId, resource, action, reason, txnId);
        logDecision(log, decisionId, txnId, userId, resource, action, "DENY", matchedPolicy, reason, Instant.now().toEpochMilli());
        return buildResponse("deny", decisionId, txnId, reason, matchedPolicy, userId, null);
    }

    private AuthZenResponse buildResponse(String decision, String decisionId, String txnId,
                                           String reason, String matchedPolicy, String userId, String role) {
        Map<String, Object> ctx = new LinkedHashMap<>();
        ctx.put("reason", reason);
        ctx.put("matchedPolicy", matchedPolicy);
        ctx.put("userId", userId);
        if (role != null) ctx.put("userRole", role);
        ctx.put("decisionId", decisionId);
        return new AuthZenResponse(decision, ctx, txnId);
    }

    private void logDecision(DecisionLog log, String decisionId, String txnId, String userId,
                              String resource, String action, String decision, String policy,
                              String reason, long timestamp) {
        log.add(new DecisionLogEntry(decisionId, txnId, userId, resource, action, decision, policy, reason, timestamp));
    }
}
