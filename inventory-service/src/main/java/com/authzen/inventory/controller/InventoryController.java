package com.authzen.inventory.controller;

import com.authzen.inventory.entity.InventoryItem;
import com.authzen.inventory.repository.InventoryRepository;
import com.authzen.shared.logging.AuditLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class InventoryController {

    private static final Logger log = LoggerFactory.getLogger(InventoryController.class);
    private final InventoryRepository inventoryRepo;

    public InventoryController(InventoryRepository inventoryRepo) {
        this.inventoryRepo = inventoryRepo;
    }

    @GetMapping("/inventory/{itemId}")
    public ResponseEntity<InventoryItem> getItem(@PathVariable String itemId) {
        return inventoryRepo.findById(itemId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/inventory")
    public List<InventoryItem> listItems() {
        return inventoryRepo.findAll();
    }

    @PostMapping("/inventory/{itemId}/reserve")
    public ResponseEntity<Object> reserve(
            @PathVariable String itemId,
            @RequestBody Map<String, Object> body) {

        int quantity = body.get("quantity") instanceof Number n ? n.intValue() : 1;

        return inventoryRepo.findById(itemId).map(item -> {
            if (item.getAvailableQty() < quantity) {
                log.warn("[INVENTORY] Insufficient stock: item={} available={} requested={}", itemId, item.getAvailableQty(), quantity);
                return ResponseEntity.status(409).<Object>body(Map.of("error", "Insufficient stock",
                        "available", item.getAvailableQty(), "requested", quantity));
            }
            item.setAvailableQty(item.getAvailableQty() - quantity);
            item.setReservedQty(item.getReservedQty() + quantity);
            inventoryRepo.save(item);
            log.info("[INVENTORY] Reserved item={} qty={} remaining={}", itemId, quantity, item.getAvailableQty());
            return ResponseEntity.ok((Object) item);
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "inventory-service");
    }
}
