package com.authzen.inventory;

import com.authzen.inventory.entity.InventoryItem;
import com.authzen.inventory.repository.InventoryRepository;
import com.authzen.shared.logging.AuditLogger;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataLoader implements CommandLineRunner {

    private final InventoryRepository inventoryRepo;

    public DataLoader(InventoryRepository inventoryRepo) {
        this.inventoryRepo = inventoryRepo;
    }

    @Override
    public void run(String... args) {
        inventoryRepo.save(new InventoryItem("laptop",   "Laptop Pro 15",       10, 0));
        inventoryRepo.save(new InventoryItem("monitor",  "4K Monitor",          25, 0));
        inventoryRepo.save(new InventoryItem("keyboard", "Mechanical Keyboard", 50, 0));
        AuditLogger.serviceStarted("INVENTORY", 8086);
    }
}
