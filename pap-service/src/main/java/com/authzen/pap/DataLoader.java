package com.authzen.pap;

import com.authzen.pap.entity.PolicyEntity;
import com.authzen.pap.repository.PolicyRepository;
import com.authzen.shared.logging.AuditLogger;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataLoader implements CommandLineRunner {

    private final PolicyRepository policyRepo;

    public DataLoader(PolicyRepository policyRepo) {
        this.policyRepo = policyRepo;
    }

    @Override
    public void run(String... args) {
        policyRepo.save(new PolicyEntity("P000", "Default deny all",                    "ANY",      "*",         "*",      "DENY",  1,  true));
        policyRepo.save(new PolicyEntity("P001", "Managers can create orders",          "MANAGER",  "order",     "create", "ALLOW", 10, true));
        policyRepo.save(new PolicyEntity("P002", "Managers can read orders",            "MANAGER",  "order",     "read",   "ALLOW", 10, true));
        policyRepo.save(new PolicyEntity("P003", "Analysts can read orders",            "ANALYST",  "order",     "read",   "ALLOW", 10, true));
        policyRepo.save(new PolicyEntity("P004", "Managers can reserve inventory",      "MANAGER",  "inventory", "reserve","ALLOW", 10, true));
        policyRepo.save(new PolicyEntity("P005", "Analysts can read inventory",         "ANALYST",  "inventory", "read",   "ALLOW", 10, true));
        policyRepo.save(new PolicyEntity("P006", "Inactive/suspended users denied all", "INACTIVE", "*",         "*",      "DENY",  5,  true));

        AuditLogger.policyLoaded("PAP", (int) policyRepo.count());
        AuditLogger.serviceStarted("PAP", 8082);
    }
}
