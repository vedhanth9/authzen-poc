package com.authzen.pip.repository;

import com.authzen.pip.entity.GroupMembershipEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupMembershipRepository extends JpaRepository<GroupMembershipEntity, Long> {
    List<GroupMembershipEntity> findByUserId(String userId);
    List<GroupMembershipEntity> findByGroupId(String groupId);
}
