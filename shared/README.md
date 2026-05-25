# shared

Shared library consumed by all 7 Spring Boot services. Not a runnable application — it is a JAR installed into the local Maven repository.

---

## Contents

### DTOs (`com.authzen.shared.dto`)

| Class | Purpose |
|---|---|
| `AuthZenRequest` | AuthZEN evaluation request — wraps Subject, Resource, Action, Context |
| `AuthZenResponse` | AuthZEN evaluation response — decision, context map, transactionId |
| `SubjectDto` | Subject identity (`id`, `type`) |
| `ResourceDto` | Resource identity (`id`, `type`) |
| `ActionDto` | Action name |
| `UserAttributesDto` | User profile returned by PIP — id, name, role, active, deviceCompliant, groups |
| `PolicyDto` | Policy record returned by PAP — id, subjectRole, resourceType, action, effect, priority, active |
| `TratDto` | Minted TraT — token (JWT string), transactionId, expiresAt |
| `CaepEventDto` | CAEP event — eventType, subjectId, sessionId, reason, timestamp, metadata |

### Transaction Token (`com.authzen.shared.trat`)

| Class | Purpose |
|---|---|
| `TratService` | `@Service` — generates RSA-2048 key pair on startup; `mintTrat()` signs JWTs; `validateTrat()` verifies signatures; `loadPublicKeyFromJwks()` for downstream-only mode; `getJwksJson()` returns JWKS |
| `TratClaims` | Parsed claims from a validated TraT |
| `TratValidationInterceptor` | `HandlerInterceptor` — validates `X-Transaction-Token` header; rejects expired or tampered tokens |
| `TratValidationException` | Thrown on invalid signature or malformed token |
| `TratExpiredException` | Thrown when TTL (90 seconds) has elapsed |

### Logging (`com.authzen.shared.logging`)

| Class | Purpose |
|---|---|
| `AuditLogger` | Static audit log methods — `pdpAllow`, `pdpDeny`, `tratIssued`, `tratValid`, `tratRejected`, `caepEvent`, `sessionRevoked`, `requestReceived`, `requestBlocked`, `policyLoaded`, `serviceStarted` |

---

## How to Build

From the `authzen-poc/` root directory:

```bash
mvn install -N          # install parent POM first
mvn install -pl shared  # compile and install shared JAR
```

This must be run before any service can be compiled or started.

---

## Notes

- `TratService` is annotated `@Service`. Services that need it must scan `com.authzen` (not just their own package). All three services that use it (`api-gateway`, `order-service`, `inventory-service`) declare `@SpringBootApplication(scanBasePackages = "com.authzen")`.
- In **api-gateway** mode: `TratService` generates its own RSA key pair on `@PostConstruct` — `signingEnabled = true`.
- In **downstream** mode: call `loadPublicKeyFromJwks(jwksJson)` after startup to replace the key — `signingEnabled = false`. Downstream services can only validate, not mint.
