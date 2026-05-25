# pdp-service — Policy Decision Point

The authorization brain of the system. Evaluates every access request against fetched policies and the requester's identity. Implements the AuthZEN evaluation API.

**Port:** `8081`

---

## Responsibilities

- Evaluate AuthZEN access requests (`POST /pdp/access/v1/evaluation`)
- Maintain a session store (in-memory) for revocation tracking
- Receive and process CAEP events from the SSF broker
- Log all decisions for audit and dashboard display

---

## Policy Evaluation Algorithm

For each incoming evaluation request:

```
1. Validate session
   ├── No sessionId in context           → DENY "No session provided"
   ├── Session not found in store        → DENY "No active session. Create a session first."
   └── Session found but revoked         → DENY "Session revoked: <reason>"

2. Fetch user from PIP
   ├── PIP unreachable                   → DENY "Cannot verify subject — PIP unavailable"
   ├── User not found (404)              → DENY "Unknown subject"
   └── User active=false                 → set effective role to INACTIVE

3. Fetch policies from PAP (sorted DESC by priority)
   └── PAP unreachable                   → DENY "Cannot load policies — PAP unavailable"

4. Iterate policies (highest priority first)
   ├── If DENY matches → immediate DENY (return)
   └── If ALLOW matches → record it, break (first applicable wins)

5. Result
   ├── ALLOW found → ALLOW
   └── No ALLOW    → DENY "No policy grants access" (P000 catch-all)
```

**Fail-safe:** If PIP or PAP is unavailable, the PDP denies the request. It never grants access when it cannot verify identity or load policies.

---

## API Endpoints

### Evaluate an access request (AuthZEN)
```
POST /pdp/access/v1/evaluation
Content-Type: application/json

{
  "subject":  { "id": "alice", "type": "user" },
  "resource": { "id": "*", "type": "order" },
  "action":   { "name": "create" },
  "context":  { "sessionId": "<registered-session-id>" }
}
```

Response:
```json
{
  "decision": "allow",
  "context": {
    "reason": "Access granted",
    "matchedPolicy": "P001",
    "userId": "alice",
    "userRole": "MANAGER",
    "decisionId": "<uuid>"
  },
  "transactionId": "<uuid>"
}
```

### Register a session
```
POST /pdp/sessions
Body: { "sessionId": "<uuid>", "userId": "alice" }
```

### Get session state
```
GET /pdp/sessions/{sessionId}
```

### Revoke a session manually
```
POST /pdp/sessions/{sessionId}/revoke
Body: { "reason": "..." }
```

### Receive a CAEP event (called by SSF)
```
POST /pdp/caep/notify
Body: CaepEventDto
```
Supported event types: `session-revoked`, `token-claims-change`, `device-compliance-change`, `credential-change`.
On `session-revoked`, **all sessions for that userId** are marked revoked.

### List recent decisions (last 200)
```
GET /pdp/decisions
```

### List all sessions
```
GET /pdp/sessions
```

### Health check
```
GET /pdp/health
```

---

## Configuration

```properties
server.port=8081
pip.service.url=http://localhost:8083
pap.service.url=http://localhost:8082
```

---

## Start Command

From `authzen-poc/` directory:
```bash
mvn spring-boot:run -pl pdp-service --no-transfer-progress
```

**Start after:** pip-service and pap-service should be running first. The PDP will not crash if they are down — it will deny requests until they are available.

---

## Notes

- Session store is a `ConcurrentHashMap` — resets on restart.
- Decision log is bounded to 200 entries (oldest dropped when full).
- MDC key `txn` is set on every evaluation thread for log correlation.
- The PDP does not cache policy or user data between requests — every evaluation makes fresh HTTP calls to PIP and PAP.
