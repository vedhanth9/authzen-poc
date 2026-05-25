package com.authzen.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthZenRequest {
    private SubjectDto subject;
    private ResourceDto resource;
    private ActionDto action;
    private Map<String, Object> context;
}
