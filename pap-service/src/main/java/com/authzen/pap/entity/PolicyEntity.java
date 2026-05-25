package com.authzen.pap.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "policies")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PolicyEntity {
    @Id
    private String id;
    private String description;
    private String subjectRole;
    private String resourceType;
    private String action;
    private String effect;
    private int priority;
    private boolean active;
}
