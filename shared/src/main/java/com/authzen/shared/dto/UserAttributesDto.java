package com.authzen.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserAttributesDto {
    private String id;
    private String name;
    private String role;
    private String department;
    private boolean active;
    private boolean deviceCompliant;
    private List<String> groups;
}
