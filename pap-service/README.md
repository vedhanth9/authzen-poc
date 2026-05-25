# pap-service — Policy Administration Point

Stores and serves authorization policies. The PDP fetches all active policies from here on every evaluation request.

**Port:** `8082`

---

## Responsibilities

- Persist authorization policies in H2
- Serve policies sorted by priority (highest first) for correct PDP evaluation
- Allow runtime CRUD on policies without restarting any service

---

## Seeded Policies

Loaded automatically on startup by `DataLoader.java`. Policies are evaluated **highest priority first (DESC)**. First matching policy wins.

| ID | Priority | Subject Role | Resource | Action | Effect | Description |
|---|---|---|---|---|---|---|
| P001 | 10 | MANAGER | order | create | ALLOW | Managers can create orders |
| P002 | 10 | MANAGER | order | read | ALLOW | Managers can read orders |
| P003 | 10 | ANALYST | order | read | ALLOW | Analysts can read orders |
| P004 | 10 | MANAGER | inventory | reserve | ALLOW | Managers can reserve inventory |
| P005 | 10 | ANALYST | inventory | read | ALLOW | Analysts can read inventory |
| P006 | 5 | INACTIVE | * | * | DENY | Inactive/suspended users denied all |
| P000 | 1 | ANY | * | * | DENY | Default deny all (catch-all fallback) |

### Wildcard rules
- `*` in Resource or Action means "any value"
- `ANY` in Subject Role means "any role"
- P000 is the **default deny** — it matches everything but is evaluated last because it has the lowest priority (1)

---

## API Endpoints

### List all active policies (sorted by priority DESC)
```
GET /pap/policies
```
```bash
curl http://localhost:8082/pap/policies
```

### Get a single policy
```
GET /pap/policies/{id}
```

### Create a new policy
```
POST /pap/policies
Body: { "subjectRole":"MANAGER", "resourceType":"order", "action":"delete", "effect":"ALLOW", "priority":10, "description":"..." }
```
The `id` is auto-generated as `"P" + System.currentTimeMillis()`.

### Update a policy
```
PUT /pap/policies/{id}
Body: full policy object
```

### Soft-delete a policy (sets active=false)
```
DELETE /pap/policies/{id}
```
The policy is not removed from the database — it is deactivated and excluded from evaluation.

### Health check
```
GET /pap/health
```
Returns policy count.

---

## Configuration

```properties
server.port=8082
spring.datasource.url=jdbc:h2:mem:papdb
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

H2 console: **http://localhost:8082/h2-console**
JDBC URL: `jdbc:h2:mem:papdb` (no username/password)

---

## Start Command

From `authzen-poc/` directory:
```bash
mvn spring-boot:run -pl pap-service --no-transfer-progress
```

**No dependencies** — can be started at any time.

---

## Notes

- Policies are fetched fresh on **every PDP evaluation** — no caching. Changes take effect on the next request.
- The sort order `findByActiveTrueOrderByPriorityDesc` is critical. If you see P000 being matched for all requests, verify the sort is DESC not ASC.
- Data is in-memory — resets on every restart.
