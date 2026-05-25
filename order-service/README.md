# order-service — Downstream Order Service

Manages orders. All endpoints are protected by TraT (Transaction Token) validation — only requests forwarded by the api-gateway with a valid signed JWT are accepted.

**Port:** `8085`

---

## Responsibilities

- Accept and persist orders (H2)
- Validate the `X-Transaction-Token` header on every request
- Call inventory-service to reserve stock when an order is created
- Set order status to `CONFIRMED` (stock reserved) or `REJECTED` (insufficient stock)

---

## TraT Validation

On startup, the service fetches the RSA public key from the api-gateway's JWKS endpoint:
```
GET http://localhost:8080/.well-known/trat-jwks
```
Retries 5 times with 2-second delays. Fails to start if the gateway is unreachable after all retries.

Every incoming request must include:
```
X-Transaction-Token: <JWT>
```

The interceptor checks:
- JWT signature is valid (RS256 against the fetched public key)
- JWT is not expired (90-second TTL)
- `original_resource` claim is `order` or `inventory`

Requests without a valid TraT are rejected with `401 TraT signature invalid`.

---

## Order Lifecycle

```
POST /orders
    ↓
TraT validated (resource=order, action=create)
    ↓
Order created with status=PENDING
    ↓
POST http://localhost:8086/inventory/{item}/reserve
    ├── 200 OK         → status = CONFIRMED
    └── 409/error      → status = REJECTED
    ↓
Return order object
```

---

## API Endpoints

These endpoints should be called **through the api-gateway** (`/gateway/orders`), not directly. Direct calls require a valid TraT in `X-Transaction-Token`.

### Create an order
```
POST /orders
Headers: X-Transaction-Token: <JWT>
Body: { "item": "laptop", "quantity": 1 }
```
Response: `201 Created` with order object.

### List all orders
```
GET /orders
Headers: X-Transaction-Token: <JWT>
```

### Get a single order
```
GET /orders/{id}
Headers: X-Transaction-Token: <JWT>
```

### Health check
```
GET /health
```
No TraT required.

---

## Order Entity Fields

| Field | Description |
|---|---|
| id | UUID, auto-generated |
| item | Item name (e.g., "laptop") |
| quantity | Requested quantity |
| status | `PENDING` → `CONFIRMED` or `REJECTED` |
| createdBy | User ID from the TraT subject |
| transactionId | TraT transaction ID (`txn` claim) |
| createdAt | Epoch milliseconds |

---

## Configuration

```properties
server.port=8085
gateway.url=http://localhost:8080
inventory.service.url=http://localhost:8086
spring.datasource.url=jdbc:h2:mem:orderdb
```

---

## Start Command

From `authzen-poc/` directory:
```bash
mvn spring-boot:run -pl order-service --no-transfer-progress
```

**Must start AFTER api-gateway.** The service fetches JWKS from the gateway on startup. If the gateway is not running, the service will fail after 5 retries.

**After any api-gateway restart:** Restart order-service to re-fetch the new RSA public key (JWKS).

---

## Notes

- Data is in-memory — resets on every restart.
- `TratValidationInterceptor` is registered for `/orders/**` paths, excluding `/health` and `/actuator/**`.
- `TratService` is picked up via `@SpringBootApplication(scanBasePackages = "com.authzen")`.
