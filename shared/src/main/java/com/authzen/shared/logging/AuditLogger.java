package com.authzen.shared.logging;

import com.authzen.shared.dto.CaepEventDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AuditLogger {

    private static final Logger log = LoggerFactory.getLogger("AUDIT");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private static String ts() {
        return LocalDateTime.now().format(FMT);
    }

    private static String svc(String service) {
        return String.format("%-8s", service);
    }

    public static void pdpAllow(String service, String user, String resource, String action, String policy, String txn) {
        log.info("[AUDIT] [{}] [{}] ✅ PDP_ALLOW       | user={} | resource={} | action={} | policy={} | txn={}",
                ts(), svc(service), user, resource, action, policy, txn);
    }

    public static void pdpDeny(String service, String user, String resource, String action, String reason, String txn) {
        log.info("[AUDIT] [{}] [{}] ❌ PDP_DENY        | user={} | resource={} | action={} | reason={} | txn={}",
                ts(), svc(service), user, resource, action, reason, txn);
    }

    public static void tratIssued(String service, String user, String txn, long ttlSeconds) {
        log.info("[AUDIT] [{}] [{}] 🔑 TRAT_ISSUED     | user={} | txn={} | expires={}s",
                ts(), svc(service), user, txn, ttlSeconds);
    }

    public static void tratValid(String service, String user, String txn) {
        log.info("[AUDIT] [{}] [{}] ✅🔑 TRAT_VALID    | user={} | txn={}",
                ts(), svc(service), user, txn);
    }

    public static void tratRejected(String service, String reason, String txn) {
        log.info("[AUDIT] [{}] [{}] 🚫🔑 TRAT_REJECTED | reason={} | txn={}",
                ts(), svc(service), reason, txn);
    }

    public static void tratExpired(String service, String reason, String txn) {
        log.info("[AUDIT] [{}] [{}] ⏰🔑 TRAT_EXPIRED  | reason={} | txn={}",
                ts(), svc(service), reason, txn);
    }

    public static void caepEvent(String service, CaepEventDto event) {
        log.info("[AUDIT] [{}] [{}] 📡 CAEP_EVENT      | type={} | user={} | reason={}",
                ts(), svc(service), event.getEventType(), event.getSubjectId(), event.getReason());
    }

    public static void sessionRevoked(String service, String userId, String sessionId) {
        log.info("[AUDIT] [{}] [{}] 🔴 SESSION_REVOKED | user={} | sessionId={}",
                ts(), svc(service), userId, sessionId);
    }

    public static void sessionActive(String service, String userId, String sessionId) {
        log.info("[AUDIT] [{}] [{}] 🟢 SESSION_ACTIVE  | user={} | sessionId={}",
                ts(), svc(service), userId, sessionId);
    }

    public static void requestReceived(String service, String method, String path, String user) {
        log.info("[AUDIT] [{}] [{}] 📥 REQUEST_RECEIVED | user={} | {} {}",
                ts(), svc(service), user, method, path);
    }

    public static void requestForwarded(String service, String user, int status, long latencyMs) {
        log.info("[AUDIT] [{}] [{}] 📤 REQUEST_FORWARDED | user={} | status={} | latency={}ms",
                ts(), svc(service), user, status, latencyMs);
    }

    public static void requestBlocked(String service, String user, int status, String reason) {
        log.info("[AUDIT] [{}] [{}] 🛑 REQUEST_BLOCKED  | user={} | status={} | reason={}",
                ts(), svc(service), user, status, reason);
    }

    public static void policyLoaded(String service, int count) {
        log.info("[AUDIT] [{}] [{}] 📋 POLICY_LOADED   | count={}",
                ts(), svc(service), count);
    }

    public static void serviceStarted(String service, int port) {
        log.info("[AUDIT] [{}] [{}] 🚀 SERVICE_STARTED | port={}",
                ts(), svc(service), port);
    }
}
