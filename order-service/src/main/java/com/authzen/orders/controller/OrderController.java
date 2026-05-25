package com.authzen.orders.controller;

import com.authzen.orders.client.InventoryClient;
import com.authzen.orders.entity.OrderEntity;
import com.authzen.orders.repository.OrderRepository;
import com.authzen.shared.logging.AuditLogger;
import com.authzen.shared.trat.TratClaims;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@CrossOrigin(origins = "*")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final OrderRepository orderRepo;
    private final InventoryClient inventoryClient;

    public OrderController(OrderRepository orderRepo, InventoryClient inventoryClient) {
        this.orderRepo = orderRepo;
        this.inventoryClient = inventoryClient;
    }

    @PostMapping("/orders")
    public ResponseEntity<Object> createOrder(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        TratClaims claims = (TratClaims) request.getAttribute("tratClaims");
        String trat = request.getHeader("X-Transaction-Token");
        String requestId = request.getHeader("X-Request-Id");
        if (requestId == null) requestId = UUID.randomUUID().toString();

        String item = String.valueOf(body.get("item"));
        int quantity = body.get("quantity") instanceof Number n ? n.intValue() : 1;

        OrderEntity order = new OrderEntity(
                UUID.randomUUID().toString(), item, quantity,
                "PENDING", claims.getSubject(), claims.getTransactionId(), Instant.now().toEpochMilli());
        orderRepo.save(order);

        log.info("[ORDER] Created order id={} item={} qty={} user={}", order.getId(), item, quantity, claims.getSubject());

        // Call inventory to reserve stock
        try {
            ResponseEntity<Object> inventoryResponse = inventoryClient.reserve(item, quantity, trat, requestId);
            if (inventoryResponse.getStatusCode().is2xxSuccessful()) {
                order.setStatus("CONFIRMED");
            } else {
                order.setStatus("REJECTED");
            }
        } catch (Exception e) {
            log.warn("[ORDER] Inventory reservation failed: {}", e.getMessage());
            order.setStatus("REJECTED");
            orderRepo.save(order);
            return ResponseEntity.status(409).body(Map.of(
                    "error", "Inventory reservation failed",
                    "orderId", order.getId(),
                    "status", "REJECTED"));
        }

        orderRepo.save(order);
        AuditLogger.serviceStarted("ORDER-SVC", 8085);
        return ResponseEntity.status(201).body(order);
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderEntity> getOrder(@PathVariable String orderId) {
        return orderRepo.findById(orderId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/orders")
    public List<OrderEntity> listOrders() {
        return orderRepo.findAll();
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "order-service");
    }
}
