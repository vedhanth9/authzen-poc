# api-gateway — Policy Enforcement Point (PEP)

The single entry point for all client requests. Enforces authorization by consulting the PDP before forwarding requests downstream. Mints Transaction Tokens (TraTs) for verified requests. Hosts the live dashboard.

**Port:** `8080`

---

## Responsibilities

- Enforce session requirement — reject requests with no or unregistered session
- Call the PDP (AuthZEN `POST /pdp/access/v1/evaluation`) for every request
- On allow: mint a short-lived RSA-signed TraT and forward to downstream with `X-Transaction-Token` header
- On deny: return `403`. If the denial was policy-based (not infrastructure), auto-revoke the session via CAEP
- Publish CAEP events to SSF (admin revocations, auto-revocations)
- Serve the live dashboard at `/dashboard`
- Expose JWKS at `/.well-known/trat-jwks` so downstream services can validate TraTs

---

## Session Enforcement

Every gateway endpoint requires:
- `X-User-Id` header — the requesting user
- `X-Session-Id` header — a session previously registered via `POST /gateway/admin/sessions`

If `X-Session-Id` is absent → `403 No active session` (blocked at gateway before calling PDP).

If the session exists but is unregistered in PDP → `403 No active session. Create a session first.`

If the session is revoked → `403 Session revoked: <reason>`

---

## Auto Session Revocation

When a request results in a policy-based DENY, the gateway automatically fires a `session-revoked` CAEP event to SSF. This propagates to the PDP, which marks all sessions for that user as revoked.

**Revocation is triggered when deny reason is NOT:**
- "Session revoked: ..." (already revoked)
- "unavailable" (infrastructure error)
- "Unknown subject" (PIP error)
- "No active session" / "No session" (session not found)

After auto-revocation, the user must create a new session via `POST /gateway/admin/sessions`.

---

## Transaction Token (TraT) Flow

```
Gateway receives allowed request
    ↓
Mints TraT JWT (RS256, 90s TTL) with:
  - sub: userId
  - txn: new UUID (transaction ID)
  - original_resource, original_action
  - pdp_decision_id
  - iss: api-gateway
    ↓
Forwards request to downstream with X-Transaction-Token header
    ↓
Downstream validates signature via JWKS (/.well-known/trat-jwks)
```

The RSA key pair is generated fresh on every api-gateway startup. Downstream services must re-fetch JWKS after each gateway restart.

---

## API Endpoints

### Orders
```
POST /gateway/orders          — create order (requires MANAGER role)
GET  /gateway/orders          — list orders (MANAGER or ANALYST)
GET  /gateway/orders/{id}     — get order   (MANAGER or ANALYST)
```
All require `X-User-Id` and `X-Session-Id` headers.

### Inventory
```
GET  /gateway/inventory/{itemId}         — read inventory item (MANAGER or ANALYST)
POST /gateway/inventory/{itemId}/reserve — reserve inventory   (MANAGER only)
```

### Admin
```
POST /gateway/admin/sessions   — create and register a new session
Body: {"userId": "alice"}
Response: {"sessionId": "<uuid>", "userId": "alice"}

POST /gateway/admin/revoke     — revoke all sessions for a user (fires CAEP event)
Body: {"userId": "alice", "reason": "..."}
```

### Dashboard
```
GET /dashboard       — live dashboard HTML
GET /dashboard/data  — JSON data for all dashboard panels
```

### JWKS
```
GET /.well-known/trat-jwks  — RSA public key in JWKS format
```

### Request Log
```
GET /gateway/requests  — last 200 gateway requests with PDP decision and TraT info
```

### Health
```
GET /gateway/health
```

---

## Configuration

```properties
server.port=8080
pdp.service.url=http://localhost:8081
ssf.service.url=http://localhost:8084
pap.service.url=http://localhost:8082
order.service.url=http://localhost:8085
inventory.service.url=http://localhost:8086
```

---

## Start Command

From `authzen-poc/` directory:
```bash
mvn spring-boot:run -pl api-gateway --no-transfer-progress
```

**Start after:** pdp-service and ssf-service. The gateway makes per-request calls to PDP — it will not crash if PDP is down but will return `503`.

**Important:** After starting the gateway, start order-service and inventory-service so they can fetch the JWKS.

---

## Dashboard

Open **http://localhost:8080/dashboard** in a browser.

The dashboard auto-refreshes every 2 seconds and displays:
- Demo Controls (top) — create sessions, revoke users, fire test requests
- Stat cards — total requests, allows, denies, active sessions
- Recent PDP Decisions table
- CAEP Events feed
- Active Sessions list
- Gateway Request Log
- Current Policies table

**If dashboard changes are not visible:** The browser may be caching the page. Press `Ctrl+Shift+R` to hard-refresh. If still stale, the `target/classes/static/dashboard.html` may need updating — copy from `src/main/resources/static/dashboard.html`.

---

## Notes

- Request log is bounded to 200 entries.
- RSA key pair is generated fresh on every startup — this invalidates all previously issued TraTs and requires downstream services to re-fetch JWKS.
- `TratService` is picked up via `@SpringBootApplication(scanBasePackages = "com.authzen")` — necessary because `TratService` lives in the `com.authzen.shared` package.
