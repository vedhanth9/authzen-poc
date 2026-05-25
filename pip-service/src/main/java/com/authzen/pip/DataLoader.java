package com.authzen.pip;

import com.authzen.pip.entity.GroupMembershipEntity;
import com.authzen.pip.entity.UserEntity;
import com.authzen.pip.repository.GroupMembershipRepository;
import com.authzen.pip.repository.UserRepository;
import com.authzen.shared.logging.AuditLogger;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataLoader implements CommandLineRunner {

    private final UserRepository userRepo;
    private final GroupMembershipRepository groupRepo;

    public DataLoader(UserRepository userRepo, GroupMembershipRepository groupRepo) {
        this.userRepo = userRepo;
        this.groupRepo = groupRepo;
    }

    @Override
    public void run(String... args) {
        userRepo.save(new UserEntity("alice",   "Alice Johnson", "MANAGER", "Engineering", true,  true));
        userRepo.save(new UserEntity("bob",     "Bob Smith",     "ANALYST",  "Engineering", true,  true));
        userRepo.save(new UserEntity("charlie", "Charlie Brown", "ANALYST",  "Engineering", false, false));

        groupRepo.save(new GroupMembershipEntity(null, "order-approvers",    "alice"));
        groupRepo.save(new GroupMembershipEntity(null, "order-readers",      "alice"));
        groupRepo.save(new GroupMembershipEntity(null, "order-readers",      "bob"));
        groupRepo.save(new GroupMembershipEntity(null, "inventory-managers", "alice"));
        groupRepo.save(new GroupMembershipEntity(null, "inventory-readers",  "bob"));

        AuditLogger.serviceStarted("PIP", 8083);
    }
}
