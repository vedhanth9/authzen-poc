package com.authzen.pip.controller;

import com.authzen.pip.entity.UserEntity;
import com.authzen.pip.repository.GroupMembershipRepository;
import com.authzen.pip.repository.UserRepository;
import com.authzen.shared.dto.UserAttributesDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/pip")
@CrossOrigin(origins = "*")
public class PipController {

    private static final Logger log = LoggerFactory.getLogger(PipController.class);

    private final UserRepository userRepo;
    private final GroupMembershipRepository groupRepo;

    public PipController(UserRepository userRepo, GroupMembershipRepository groupRepo) {
        this.userRepo = userRepo;
        this.groupRepo = groupRepo;
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<UserAttributesDto> getUser(@PathVariable String userId) {
        return userRepo.findById(userId)
                .map(u -> {
                    log.info("[PIP] User lookup: userId={} → found, role={}, active={}", userId, u.getRole(), u.isActive());
                    return ResponseEntity.ok(toDto(u));
                })
                .orElseGet(() -> {
                    log.info("[PIP] User lookup: userId={} → NOT FOUND", userId);
                    return ResponseEntity.notFound().build();
                });
    }

    @GetMapping("/users")
    public List<UserAttributesDto> getAllUsers() {
        return userRepo.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @GetMapping("/groups/{groupId}/members")
    public List<String> getGroupMembers(@PathVariable String groupId) {
        return groupRepo.findByGroupId(groupId).stream()
                .map(g -> g.getUserId())
                .collect(Collectors.toList());
    }

    @PutMapping("/users/{userId}/status")
    public ResponseEntity<UserAttributesDto> updateStatus(
            @PathVariable String userId,
            @RequestBody Map<String, Object> body) {
        return userRepo.findById(userId).map(u -> {
            if (body.containsKey("active")) {
                u.setActive((Boolean) body.get("active"));
            }
            if (body.containsKey("deviceCompliant")) {
                u.setDeviceCompliant((Boolean) body.get("deviceCompliant"));
            }
            userRepo.save(u);
            log.info("[PIP] User status updated: userId={}, active={}, deviceCompliant={}", userId, u.isActive(), u.isDeviceCompliant());
            return ResponseEntity.ok(toDto(u));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "pip-service");
    }

    private UserAttributesDto toDto(UserEntity u) {
        List<String> groups = groupRepo.findByUserId(u.getId()).stream()
                .map(g -> g.getGroupId())
                .collect(Collectors.toList());
        return new UserAttributesDto(u.getId(), u.getName(), u.getRole(), u.getDepartment(),
                u.isActive(), u.isDeviceCompliant(), groups);
    }
}
