# AuthZEN / CAEP / SSF / Transaction Tokens — Spring Boot POC

A runnable 7-service demonstration of three complementary OpenID/IETF standards that together form a **real-time, zero-trust authorization fabric**.

---

## What This Demonstrates

| Standard | Role in this POC |
|---|---|
| **AuthZEN** | Standardizes the PEP→PDP API. Every service asks one central brain "can alice create an order?" instead of having siloed auth logic everywhere. |
| **CAEP / SSF** | When a session is revoked, a CAEP event flows through the SSF broker to the PDP immediately. The next authorization decision reflects reality — not a stale token. |
| **Transaction Tokens (TraTs)** | Short-lived RSA-signed JWTs minted at the gateway after a positive PDP decision. Downstream services validate the signature instead of calling the PDP again — zero-trust without per-hop overhead. |

---

## Architecture

```
                        ┌─────────────┐
                        │  SSF/CAEP   │ :8084
                        │   Broker    │◄── Admin / IdP fires events
                        └──────┬──────┘
                               │ POST /pdp/caep/notify
                               ▼
Client ──► API Gateway ──► PDP Service ◄──► PIP Service  :8083
 :any       :8080  (PEP)    :8081           PAP Service  :8082
                 │
                 │ X-Transaction-Token (TraT JWT)
                 ▼
           Order Service  :8085
                 │
                 │ same TraT
                 ▼
        Inventory Service :8086
```

---

## Demo Users

| User | Full Name | Role | Active | Device Compliant |
|---|---|---|---|---|
| alice | Alice Johnson | MANAGER | Yes | Yes |
| bob | Bob Smith | ANALYST | Yes | Yes |
| charlie | Charlie Brown | ANALYST | No (suspended) | No |

## Demo Policies

| ID | Priority | Role | Resource | Action | Effect |
|---|---|---|---|---|---|
| P001 | 10 | MANAGER | order | create | ALLOW |
| P002 | 10 | MANAGER | order | read | ALLOW |
| P003 | 10 | ANALYST | order | read | ALLOW |
| P004 | 10 | MANAGER | inventory | reserve | ALLOW |
| P005 | 10 | ANALYST | inventory | read | ALLOW |
| P006 | 5 | INACTIVE | * | * | DENY |
| P000 | 1 | ANY | * | * | DENY (default) |

Policies are evaluated highest-priority first (DESC). First match wins.

---

## Quick Start

See **[QUICKSTART.md](QUICKSTART.md)** for full instructions including common mistakes and fixes.

**Prerequisites:** Java 17+, Maven 3.8+

```bash
cd authzen-poc
mvn install -N          # install parent POM
mvn install -pl shared  # install shared library
```

Then start services in this order (one terminal each):
```bash
mvn spring-boot:run -pl pip-service
mvn spring-boot:run -pl pap-service
mvn spring-boot:run -pl ssf-service
mvn spring-boot:run -pl pdp-service
mvn spring-boot:run -pl api-gateway
mvn spring-boot:run -pl order-service
mvn spring-boot:run -pl inventory-service
```

Open the dashboard: **http://localhost:8080/dashboard**

---

## Service Endpoints

| Service | Port | Key Endpoints |
|---|---|---|
| api-gateway (PEP) | 8080 | `POST /gateway/orders`, `GET /dashboard`, `GET /.well-known/trat-jwks` |
| pdp-service | 8081 | `POST /pdp/access/v1/evaluation`, `POST /pdp/caep/notify`, `GET /pdp/decisions` |
| pap-service | 8082 | `GET /pap/policies`, `POST /pap/policies` |
| pip-service | 8083 | `GET /pip/users/{id}`, `PUT /pip/users/{id}/status` |
| ssf-service | 8084 | `POST /ssf/events`, `GET /ssf/events`, `GET /ssf/streams` |
| order-service | 8085 | `POST /orders`, `GET /orders` |
| inventory-service | 8086 | `GET /inventory/{id}`, `POST /inventory/{id}/reserve` |

---

## Demo Flows

### Flow A — Happy path (alice creates an order)
```bash
SESSION=$(curl -s -X POST http://localhost:8080/gateway/admin/sessions \
  -H "Content-Type: application/json" -d '{"userId":"alice"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['sessionId'])")

curl -X POST http://localhost:8080/gateway/orders \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" -H "X-Session-Id: $SESSION" \
  -d '{"item":"laptop","quantity":1}'
```
Expected: `201` — order CONFIRMED, inventory decremented.

### Flow B — Insufficient privileges (bob tries to create)
```bash
SESSION=$(curl -s -X POST http://localhost:8080/gateway/admin/sessions \
  -H "Content-Type: application/json" -d '{"userId":"bob"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['sessionId'])")

curl -X POST http://localhost:8080/gateway/orders \
  -H "Content-Type: application/json" \
  -H "X-User-Id: bob" -H "X-Session-Id: $SESSION" \
  -d '{"item":"laptop","quantity":1}'
```
Expected: `403` — denied, **session auto-revoked** via CAEP.

### Flow C — Real-time CAEP revocation
```bash
SESSION=$(curl -s -X POST http://localhost:8080/gateway/admin/sessions \
  -H "Content-Type: application/json" -d '{"userId":"alice"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['sessionId'])")

# Revoke alice
curl -X POST http://localhost:8080/gateway/admin/revoke \
  -H "Content-Type: application/json" \
  -d '{"userId":"alice","reason":"Suspicious activity"}'

# Alice tries again — immediately denied
curl -X POST http://localhost:8080/gateway/orders \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" -H "X-Session-Id: $SESSION" \
  -d '{"item":"monitor","quantity":1}'
```
Expected: `403` — "Session revoked: Suspicious activity".

### Flow D — TraT tamper detection
```bash
# Send a malformed/tampered token directly to order-service (bypassing gateway)
curl -X POST http://localhost:8085/orders \
  -H "Content-Type: application/json" \
  -H "X-Transaction-Token: eyJhbGciOiJSUzI1NiJ9.tampered.invalidsignature" \
  -d '{"item":"laptop","quantity":1}'
```
Expected: `401` — "TraT signature invalid".

### Flow E — Suspended user
```bash
SESSION=$(curl -s -X POST http://localhost:8080/gateway/admin/sessions \
  -H "Content-Type: application/json" -d '{"userId":"charlie"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['sessionId'])")

curl -X GET http://localhost:8080/gateway/orders \
  -H "X-User-Id: charlie" -H "X-Session-Id: $SESSION"
```
Expected: `403` — "User account is inactive".

---

## H2 Database Consoles

| Service | URL | JDBC URL |
|---|---|---|
| PIP (users) | http://localhost:8083/h2-console | `jdbc:h2:mem:pipdb` |
| PAP (policies) | http://localhost:8082/h2-console | `jdbc:h2:mem:papdb` |

Leave username/password blank and click Connect.

---

## How It Works

**AuthZEN:** The `api-gateway` acts as the PEP. Every request triggers `POST /pdp/access/v1/evaluation` with a standard AuthZEN payload `{subject, resource, action, context}`. The PDP is the single place where policy logic lives.

**CAEP / SSF:** When an admin fires `POST /gateway/admin/revoke`, the gateway publishes a `session-revoked` CAEP event to SSF. SSF fans it out to the PDP. The PDP marks the session revoked in memory. The next evaluation for that session is denied instantly. Additionally, any unauthorized access attempt auto-triggers a CAEP revocation — the user must create a new session to continue.

**Transaction Tokens:** After a positive PDP decision, the gateway mints an RSA-signed JWT (TraT) with a 90-second TTL. The TraT carries `sub`, `txn`, `original_resource`, `original_action`, and `pdp_decision_id`. Downstream services validate the JWT signature against the gateway's public key (fetched via JWKS on startup). No PDP call needed downstream.

**Session Enforcement:** All gateway endpoints require a valid registered session (`X-Session-Id` header). Sessions must be explicitly created via `POST /gateway/admin/sessions`. An unregistered or missing session is denied at the gateway before reaching the PDP.

---

## Module Structure

```
authzen-poc/
├── shared/            — DTOs, TratService, TratValidationInterceptor, AuditLogger
├── pip-service/       — Policy Information Point (user attributes, H2)
├── pap-service/       — Policy Administration Point (policies, H2)
├── pdp-service/       — Policy Decision Point (evaluation engine)
├── ssf-service/       — SSF/CAEP event broker
├── api-gateway/       — PEP + TraT minting + dashboard
├── order-service/     — Downstream service (TraT-validated)
└── inventory-service/ — Downstream service (TraT-validated)
```
