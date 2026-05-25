package com.authzen.pap.repository;

import com.authzen.pap.entity.PolicyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PolicyRepository extends JpaRepository<PolicyEntity, String> {
    List<PolicyEntity> findByActiveTrueOrderByPriorityDesc();
}
