# AuthZEN POC — Quick Start Guide

Complete instructions for running this project on a new local system, including known issues and their fixes.

---

## Prerequisites

| Requirement | Version | Notes |
|---|---|---|
| Java JDK | 17 or higher | Must be JDK (not JRE). Verify: `java -version` |
| Apache Maven | 3.8 or higher | Verify: `mvn -version`. See note below if not in PATH |

### Finding Maven if not in PATH

If `mvn` is not recognized, check these common locations:

**IntelliJ IDEA (bundled Maven):**
```
Windows: C:\Program Files\JetBrains\IntelliJ IDEA <version>\plugins\maven\lib\maven3\bin\mvn.cmd
Mac/Linux: /Applications/IntelliJ IDEA.app/Contents/plugins/maven/lib/maven3/bin/mvn
```

**Set it in your session (Windows PowerShell):**
```powershell
$env:PATH += ";C:\Program Files\JetBrains\IntelliJ IDEA 2025.1.2\plugins\maven\lib\maven3\bin"
```

**Set it in your session (Mac/Linux):**
```bash
export PATH="$PATH:/path/to/maven/bin"
```

No other tools required. All databases are H2 in-memory (auto-started inside each service). No Docker, no external databases.

---

## Port Map

| Service | Port | Description |
|---|---|---|
| api-gateway | 8080 | PEP — entry point for all client requests + dashboard |
| pdp-service | 8081 | PDP — policy evaluation engine |
| pap-service | 8082 | PAP — policy store (H2) |
| pip-service | 8083 | PIP — user attribute store (H2) |
| ssf-service | 8084 | SSF/CAEP — event broker |
| order-service | 8085 | Downstream service (H2) |
| inventory-service | 8086 | Downstream service (H2) |

---

## Step-by-Step Setup

### Step 1 — Clone and navigate to the project

```bash
cd authzen-poc
```

All Maven commands must be run from the `authzen-poc/` directory (where the root `pom.xml` lives).

---

### Step 2 — Install the parent POM

```bash
mvn install -N
```

The `-N` flag installs only the root POM without building submodules. This registers it in your local Maven repository so all services can resolve it.

**Why this is required:** Without this step every service build fails with:
```
Could not find artifact com.authzen:authzen-poc:pom:1.0.0
```

---

### Step 3 — Build and install the shared library

```bash
mvn install -pl shared
```

This compiles the shared DTOs, `TratService`, `TratValidationInterceptor`, and `AuditLogger` and installs the JAR into your local Maven repository.

**Why this is required:** All 7 services depend on `com.authzen:shared:1.0.0`. Without this step every service build fails with:
```
Could not find artifact com.authzen:shared:jar:1.0.0
```

---

### Step 4 — Start services in order

Open a **separate terminal window** for each service. They must be started in the order shown below.

#### Group 1 — Start together (no dependencies)

```bash
# Terminal 1
mvn spring-boot:run -pl pip-service --no-transfer-progress

# Terminal 2
mvn spring-boot:run -pl pap-service --no-transfer-progress

# Terminal 3
mvn spring-boot:run -pl ssf-service --no-transfer-progress
```

Wait until all three print `Started ... in X seconds`.

#### Group 2 — Start after Group 1

```bash
# Terminal 4
mvn spring-boot:run -pl pdp-service --no-transfer-progress
```

Wait until it prints `Started PdpServiceApplication`.

#### Group 3 — Start after pdp-service

```bash
# Terminal 5
mvn spring-boot:run -pl api-gateway --no-transfer-progress
```

Wait until it prints `Started ApiGatewayApplication`.

#### Group 4 — Start LAST (requires gateway to be up)

```bash
# Terminal 6
mvn spring-boot:run -pl order-service --no-transfer-progress

# Terminal 7
mvn spring-boot:run -pl inventory-service --no-transfer-progress
```

Both services fetch the RSA public key (JWKS) from the api-gateway on startup. They will retry 5 times with 2-second delays. If the gateway is not running they will fail to start.

---

### Step 5 — Verify all services are healthy

```bash
curl http://localhost:8083/pip/health
curl http://localhost:8082/pap/health
curl http://localhost:8084/ssf/health
curl http://localhost:8081/pdp/health
curl http://localhost:8080/gateway/health
curl http://localhost:8085/health
curl http://localhost:8086/health
```

All should return `{"status":"UP",...}`.

---

### Step 6 — Open the dashboard

```
http://localhost:8080/dashboard
```

The dashboard auto-refreshes every 2 seconds and shows live PDP decisions, CAEP events, sessions, and request logs.

---

## Running a Demo Flow (Quick Test)

### Create a session and place an order as alice

```bash
# Step 1 — Create session
curl -X POST http://localhost:8080/gateway/admin/sessions \
  -H "Content-Type: application/json" \
  -d '{"userId":"alice"}'
# Response: {"sessionId":"<UUID>","userId":"alice"}

# Step 2 — Use the sessionId from above
curl -X POST http://localhost:8080/gateway/orders \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" \
  -H "X-Session-Id: <UUID-from-step-1>" \
  -d '{"item":"laptop","quantity":1}'
# Expected: 201 Created — order CONFIRMED, inventory decremented
```

**Windows PowerShell note:** Use `Invoke-RestMethod` instead of curl for JSON bodies:
```powershell
$s = (Invoke-RestMethod -Method POST -Uri http://localhost:8080/gateway/admin/sessions `
      -ContentType application/json -Body '{"userId":"alice"}').sessionId

Invoke-RestMethod -Method POST -Uri http://localhost:8080/gateway/orders `
  -ContentType application/json `
  -Headers @{"X-User-Id"="alice";"X-Session-Id"=$s} `
  -Body '{"item":"laptop","quantity":1}'
```

---

## All Demo Flows

| Flow | What it demonstrates | Expected result |
|---|---|---|
| A — alice creates order (with valid session) | Happy path, AuthZEN allow | 201 order CONFIRMED |
| B — bob creates order | ANALYST role denied create | 403 + session auto-revoked |
| C — Revoke alice via CAEP, then she tries again | Real-time SSF→PDP revocation | 403 Session revoked |
| D — Send tampered TraT to order-service directly | TraT signature validation | 401 TraT signature invalid |
| E — charlie (suspended) reads orders | Inactive user denied | 403 User account is inactive |

---

## H2 Database Consoles (in-browser)

| Service | URL | JDBC URL |
|---|---|---|
| PIP (users) | http://localhost:8083/h2-console | `jdbc:h2:mem:pipdb` |
| PAP (policies) | http://localhost:8082/h2-console | `jdbc:h2:mem:papdb` |
| Orders | http://localhost:8085/h2-console | `jdbc:h2:mem:orderdb` |
| Inventory | http://localhost:8086/h2-console | `jdbc:h2:mem:inventorydb` |

Leave username/password blank and click Connect.

---

## Common Mistakes and Fixes

### 1. `mvn spring-boot:run -pl X -am` fails with "Unable to find main class"

**Error:**
```
Failed to execute goal: Unable to find a suitable main class, please add a 'mainClass' property
```
**Cause:** The `-am` (also-make) flag causes Maven to attempt running `spring-boot:run` on the parent POM, which has no main class.

**Fix:** Never use `-am` with `spring-boot:run`. Use only:
```bash
mvn spring-boot:run -pl pip-service
```

---

### 2. Parent POM not found

**Error:**
```
Could not find artifact com.authzen:authzen-poc:pom:1.0.0 in local repository
```
**Fix:** Run from the `authzen-poc/` directory:
```bash
mvn install -N
```

---

### 3. Shared library not found

**Error:**
```
Could not find artifact com.authzen:shared:jar:1.0.0
```
**Fix:**
```bash
mvn install -pl shared
```

---

### 4. order-service or inventory-service fails to start

**Error:**
```
Could not fetch JWKS from gateway after 5 attempts
```
**Cause:** The api-gateway was not running when order/inventory tried to fetch the RSA public key on startup.

**Fix:** Always start api-gateway and wait for it to be healthy before starting order-service and inventory-service.

---

### 5. "TraT signature invalid" after restarting api-gateway

**Error:**
```
{"error":"TraT signature invalid"}   (401 from order-service or inventory-service)
```
**Cause:** api-gateway generates a fresh RSA key pair every time it starts. The order and inventory services cache the old public key from the previous run.

**Fix:** Whenever api-gateway is restarted, also restart order-service and inventory-service so they re-fetch the new JWKS.

---

### 6. Windows PowerShell curl double-quote issue

**Error:**
```
JSON parse error: Unexpected character ('u'): was expecting double-quote to start field name
```
**Cause:** On Windows, PowerShell strips double-quotes from inline JSON strings passed to `curl.exe`.

**Fix — Option A:** Store JSON in a variable:
```powershell
$body = '{"userId":"alice"}'
curl.exe -X POST http://localhost:8080/gateway/admin/sessions -H "Content-Type: application/json" -d $body
```

**Fix — Option B:** Use `Invoke-RestMethod` (recommended for Windows):
```powershell
Invoke-RestMethod -Method POST -Uri http://localhost:8080/gateway/admin/sessions `
  -ContentType application/json -Body '{"userId":"alice"}'
```

---

### 7. 403 "No active session"

**Error:**
```json
{"error":"No active session","message":"Create a session first via POST /gateway/admin/sessions"}
```
**Cause:** All gateway endpoints require a valid registered session passed in the `X-Session-Id` header.

**Fix:** Create a session first:
```bash
curl -X POST http://localhost:8080/gateway/admin/sessions \
  -H "Content-Type: application/json" -d '{"userId":"alice"}'
```
Then include the returned `sessionId` in every subsequent request.

---

### 8. Port already in use

**Error:**
```
Port 808X is already in use
```
**Fix (Windows):**
```powershell
# Find which process is using the port
netstat -ano | Select-String ":8081 "
# Kill it
Stop-Process -Id <PID> -Force
```

**Fix (Mac/Linux):**
```bash
lsof -ti:8081 | xargs kill -9
```

---

### 9. Dashboard changes not reflected in browser

**Cause:** Either the browser has cached the old HTML, or Spring Boot is serving `target/classes/static/dashboard.html` which was not updated.

**Fix — Browser cache:**
Press `Ctrl+Shift+R` (Windows/Linux) or `Cmd+Shift+R` (Mac) to hard-refresh.

**Fix — target/classes not updated:**
Copy the source file to target manually:
```bash
cp api-gateway/src/main/resources/static/dashboard.html \
   api-gateway/target/classes/static/dashboard.html
```
Or recompile the module:
```bash
mvn compile -pl api-gateway
```

---

### 10. 403 "Session revoked" immediately after making a request

**Cause:** When a user attempts an unauthorized action (e.g., bob tries to create an order), their session is automatically revoked via a CAEP event. All subsequent requests with that session ID are blocked.

**Fix:** Create a new session:
```bash
curl -X POST http://localhost:8080/gateway/admin/sessions \
  -H "Content-Type: application/json" -d '{"userId":"bob"}'
```

---

### 11. Services are up but PDP always returns deny

**Cause:** Policy evaluation order bug — was fixed by sorting policies DESC by priority. If you see P000 matching for all requests, ensure the PAP repository uses `findByActiveTrueOrderByPriorityDesc`.

**Verify:**
```bash
curl http://localhost:8082/pap/policies
```
The first policy returned should be `P001` (priority=10), not `P000` (priority=1).

---

## Service Dependencies at a Glance

```
pip-service  ──┐
               ├──► pdp-service ──┐
pap-service  ──┘                  │
                                  ├──► api-gateway ──┬──► order-service
ssf-service ──────────────────────┘                  └──► inventory-service
```

- pip + pap + ssf: no startup dependencies
- pdp: calls pip + pap at request time (fail-safe: denies if either is down)
- api-gateway: calls pdp + ssf + order + inventory at request time
- order + inventory: MUST fetch JWKS from api-gateway on startup

---

## Stopping All Services

Close each terminal window, or send `Ctrl+C` in each terminal.

All data is in-memory — it resets on every restart.
