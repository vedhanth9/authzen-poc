# pip-service — Policy Information Point

Provides user identity and attribute data to the PDP. Acts as the single source of truth for who a user is and what attributes they carry.

**Port:** `8083`

---

## Responsibilities

- Store and serve user profiles (name, role, department, active status, device compliance)
- Store and serve group memberships
- Allow admin updates to user status (activate / suspend)

---

## Seeded Data

Loaded automatically on startup by `DataLoader.java`:

### Users

| ID | Full Name | Role | Department | Active | Device Compliant |
|---|---|---|---|---|---|
| alice | Alice Johnson | MANAGER | Engineering | true | true |
| bob | Bob Smith | ANALYST | Engineering | true | true |
| charlie | Charlie Brown | ANALYST | Engineering | **false** | **false** |

### Group Memberships

| Group | Members |
|---|---|
| order-approvers | alice |
| order-readers | alice, bob |
| inventory-managers | alice |
| inventory-readers | bob |

---

## API Endpoints

### Get a user
```
GET /pip/users/{userId}
```
Returns `UserAttributesDto` with role, active status, device compliance, and group list.

```bash
curl http://localhost:8083/pip/users/alice
curl http://localhost:8083/pip/users/bob
curl http://localhost:8083/pip/users/charlie
```

### List all users
```
GET /pip/users
```

### Get group members
```
GET /pip/groups/{groupId}/members
```
```bash
curl http://localhost:8083/pip/groups/order-readers/members
```

### Update user status
```
PUT /pip/users/{userId}/status
Body: {"active": true|false}
```
```bash
curl -X PUT http://localhost:8083/pip/users/charlie/status \
  -H "Content-Type: application/json" -d '{"active": true}'
```

### Health check
```
GET /pip/health
```

---

## Configuration

```properties
server.port=8083
spring.datasource.url=jdbc:h2:mem:pipdb
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

H2 console: **http://localhost:8083/h2-console**
JDBC URL: `jdbc:h2:mem:pipdb` (no username/password)

---

## Start Command

From `authzen-poc/` directory:
```bash
mvn spring-boot:run -pl pip-service --no-transfer-progress
```

**No dependencies** — can be started at any time.

---

## Notes

- The `active=false` flag causes the PDP to treat the user's role as `INACTIVE`, matching policy P006 (deny all inactive users).
- Data is in-memory — resets on every restart.
- `deviceCompliant` is stored but not currently used in policy evaluation. It is available for future policy rules.
