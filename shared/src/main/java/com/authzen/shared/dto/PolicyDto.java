package com.authzen.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PolicyDto {
    private String id;
    private String description;
    private String subjectRole;
    private String resourceType;
    private String action;
    private String effect;
    private int priority;
    private boolean active;
}
