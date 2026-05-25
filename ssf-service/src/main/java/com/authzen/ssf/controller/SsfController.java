package com.authzen.ssf.controller;

import com.authzen.shared.dto.CaepEventDto;
import com.authzen.shared.logging.AuditLogger;
import com.authzen.ssf.model.ReceiverRegistration;
import com.authzen.ssf.service.EventDispatchService;
import com.authzen.ssf.store.EventHistoryStore;
import com.authzen.ssf.store.ReceiverStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/ssf")
@CrossOrigin(origins = "*")
public class SsfController {

    private static final Set<String> VALID_EVENT_TYPES = Set.of(
            "session-revoked", "token-claims-change", "device-compliance-change", "credential-change");

    private final ReceiverStore receiverStore;
    private final EventHistoryStore eventHistoryStore;
    private final EventDispatchService dispatchService;

    public SsfController(ReceiverStore receiverStore, EventHistoryStore eventHistoryStore,
                         EventDispatchService dispatchService) {
        this.receiverStore = receiverStore;
        this.eventHistoryStore = eventHistoryStore;
        this.dispatchService = dispatchService;
    }

    @PostMapping("/events")
    public ResponseEntity<Map<String, String>> publishEvent(@RequestBody CaepEventDto event) {
        if (!VALID_EVENT_TYPES.contains(event.getEventType())) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    "Unknown event type: " + event.getEventType() + ". Valid: " + VALID_EVENT_TYPES));
        }
        if (event.getTimestamp() == 0) event.setTimestamp(Instant.now().toEpochMilli());
        eventHistoryStore.add(event);
        AuditLogger.caepEvent("SSF", event);
        dispatchService.dispatch(event);
        return ResponseEntity.accepted().body(Map.of("status", "accepted", "eventType", event.getEventType()));
    }

    @GetMapping("/events")
    public List<CaepEventDto> getEvents() {
        return eventHistoryStore.getAll();
    }

    @PostMapping("/streams")
    public ResponseEntity<ReceiverRegistration> registerReceiver(@RequestBody ReceiverRegistration registration) {
        registration.setRegisteredAt(Instant.now().toEpochMilli());
        receiverStore.add(registration);
        return ResponseEntity.status(201).body(registration);
    }

    @GetMapping("/streams")
    public List<ReceiverRegistration> getReceivers() {
        return receiverStore.getAll();
    }

    @DeleteMapping("/streams/{receiverId}")
    public ResponseEntity<Void> removeReceiver(@PathVariable String receiverId) {
        receiverStore.remove(receiverId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "ssf-service",
                "receivers", receiverStore.getAll().size(),
                "eventsPublished", eventHistoryStore.getTotalPublished());
    }
}
