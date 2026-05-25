package com.authzen.pap.controller;

import com.authzen.pap.entity.PolicyEntity;
import com.authzen.pap.repository.PolicyRepository;
import com.authzen.shared.logging.AuditLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/pap")
@CrossOrigin(origins = "*")
public class PapController {

    private static final Logger log = LoggerFactory.getLogger(PapController.class);

    private final PolicyRepository policyRepo;

    public PapController(PolicyRepository policyRepo) {
        this.policyRepo = policyRepo;
    }

    @GetMapping("/policies")
    public List<PolicyEntity> getPolicies() {
        List<PolicyEntity> policies = policyRepo.findByActiveTrueOrderByPriorityDesc();
        log.debug("[PAP] Fetched {} active policies", policies.size());
        return policies;
    }

    @GetMapping("/policies/{id}")
    public ResponseEntity<PolicyEntity> getPolicy(@PathVariable String id) {
        return policyRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/policies")
    public ResponseEntity<PolicyEntity> createPolicy(@RequestBody PolicyEntity policy) {
        policy.setId("P" + System.currentTimeMillis());
        policy.setActive(true);
        PolicyEntity saved = policyRepo.save(policy);
        log.info("[PAP] Policy created: id={}, desc={}", saved.getId(), saved.getDescription());
        return ResponseEntity.created(URI.create("/pap/policies/" + saved.getId())).body(saved);
    }

    @PutMapping("/policies/{id}")
    public ResponseEntity<PolicyEntity> updatePolicy(@PathVariable String id, @RequestBody PolicyEntity policy) {
        if (!policyRepo.existsById(id)) return ResponseEntity.notFound().build();
        policy.setId(id);
        PolicyEntity saved = policyRepo.save(policy);
        log.info("[PAP] Policy updated: id={}", id);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/policies/{id}")
    public ResponseEntity<Void> deletePolicy(@PathVariable String id) {
        return policyRepo.findById(id).map(p -> {
            p.setActive(false);
            policyRepo.save(p);
            log.info("[PAP] Policy soft-deleted: id={}", id);
            return ResponseEntity.noContent().<Void>build();
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "pap-service",
                "policyCount", policyRepo.findByActiveTrueOrderByPriorityDesc().size());
    }
}
