# inventory-service — Downstream Inventory Service

Manages inventory stock levels. All endpoints are protected by TraT (Transaction Token) validation. Handles reservation requests from order-service.

**Port:** `8086`

---

## Responsibilities

- Serve inventory item stock levels
- Reserve (decrement) stock on valid reservation requests
- Validate the `X-Transaction-Token` header on every non-health request

---

## Seeded Inventory

Loaded automatically on startup by `DataLoader.java`:

| Item ID | Name | Available Qty | Reserved Qty |
|---|---|---|---|
| laptop | Laptop | 10 | 0 |
| monitor | Monitor | 25 | 0 |
| keyboard | Keyboard | 50 | 0 |

---

## TraT Validation

On startup, fetches the RSA public key from:
```
GET http://localhost:8080/.well-known/trat-jwks
```
Retries 5 times with 2-second delays.

Validates `X-Transaction-Token` on all `/inventory/**` requests. Accepted `original_resource` values: `order` or `inventory`.

---

## API Endpoints

These endpoints should be called **through the api-gateway** (`/gateway/inventory`), not directly. Direct calls require a valid TraT in `X-Transaction-Token`.

### Get an item
```
GET /inventory/{itemId}
Headers: X-Transaction-Token: <JWT>
```
```bash
# Through gateway:
curl http://localhost:8080/gateway/inventory/laptop \
  -H "X-User-Id: alice" -H "X-Session-Id: <session>"
```

### List all items
```
GET /inventory
Headers: X-Transaction-Token: <JWT>
```

### Reserve stock
```
POST /inventory/{itemId}/reserve
Headers: X-Transaction-Token: <JWT>
Body: { "quantity": 1 }
```
- Returns `200` with updated item if stock is sufficient
- Returns `409 Insufficient stock` if `availableQty < quantity`

Decrements `availableQty` and increments `reservedQty` atomically (within the same JPA transaction).

### Health check
```
GET /health
```
No TraT required.

---

## Inventory Item Fields

| Field | Description |
|---|---|
| id | Item identifier (e.g., "laptop") |
| name | Display name |
| availableQty | Currently available for reservation |
| reservedQty | Total quantity reserved |

---

## Configuration

```properties
server.port=8086
gateway.url=http://localhost:8080
spring.datasource.url=jdbc:h2:mem:inventorydb
```

---

## Start Command

From `authzen-poc/` directory:
```bash
mvn spring-boot:run -pl inventory-service --no-transfer-progress
```

**Must start AFTER api-gateway.** Fetches JWKS from the gateway on startup.

**After any api-gateway restart:** Restart inventory-service to re-fetch the new RSA public key.

---

## Notes

- Data is in-memory — resets on every restart. Initial stock (laptop=10, monitor=25, keyboard=50) is reloaded on each start.
- `TratValidationInterceptor` is registered for `/inventory/**` paths, excluding `/health` and `/actuator/**`.
- `TratService` is picked up via `@SpringBootApplication(scanBasePackages = "com.authzen")`.
