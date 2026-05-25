# ssf-service — Shared Signals Framework / CAEP Broker

Implements the SSF (Shared Signals Framework) event broker. Receives security events (CAEP — Continuous Access Evaluation Profile) from publishers (e.g., api-gateway) and fans them out to all registered receivers (e.g., pdp-service).

**Port:** `8084`

---

## Responsibilities

- Accept CAEP events from any publisher
- Fan out events to all registered receivers whose subscribed event types match
- Maintain an event history (last 100 events)
- Pre-register the PDP as a receiver on startup

---

## Pre-Registered Receivers

On startup, `SsfConfig.java` automatically registers the PDP:

| Receiver ID | Callback URL | Event Types |
|---|---|---|
| pdp-receiver | http://localhost:8081/pdp/caep/notify | `*` (all events) |

---

## Supported Event Types

| Event Type | Triggered when |
|---|---|
| `session-revoked` | A session is explicitly revoked by admin, or auto-revoked by gateway on unauthorized access |
| `token-claims-change` | A user's claims/role has changed |
| `device-compliance-change` | A device's compliance status changed |
| `credential-change` | A user's credentials have changed |

Unknown event types are rejected with `400 Bad Request`.

---

## API Endpoints

### Publish a CAEP event
```
POST /ssf/events
Content-Type: application/json

{
  "eventType": "session-revoked",
  "subjectId": "alice",
  "sessionId": "<uuid>",
  "reason": "Suspicious activity",
  "timestamp": 1700000000000,
  "metadata": null
}
```
SSF immediately fans this out synchronously to all matching receivers.

### List recent events (last 100, newest first)
```
GET /ssf/events
```

### Register a new receiver stream
```
POST /ssf/streams
Body: { "receiverId": "my-service", "callbackUrl": "http://...", "eventTypes": ["session-revoked"] }
```

### List all registered receivers
```
GET /ssf/streams
```

### Remove a receiver
```
DELETE /ssf/streams/{receiverId}
```

### Health check
```
GET /ssf/health
```
Returns receiver count and total events published.

---

## Configuration

```properties
server.port=8084
pdp.service.url=http://localhost:8081
```

---

## Start Command

From `authzen-poc/` directory:
```bash
mvn spring-boot:run -pl ssf-service --no-transfer-progress
```

**No startup dependencies** — can be started at any time. The PDP receiver pre-registration runs on startup; if the PDP is not yet running, registration still succeeds (it only stores the URL, not verifies it).

---

## Notes

- Fan-out is synchronous in this POC. If a receiver's callback is slow or unreachable, the `POST /ssf/events` call will be delayed but will not fail — each delivery failure is logged as a warning and the next receiver is tried.
- Event history is bounded to 100 entries.
- Receiver store uses `CopyOnWriteArrayList` — thread-safe for concurrent event delivery.
