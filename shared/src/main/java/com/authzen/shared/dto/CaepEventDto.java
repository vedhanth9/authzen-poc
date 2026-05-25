package com.authzen.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaepEventDto {
    private String eventType;
    private String subjectId;
    private String sessionId;
    private String reason;
    private long timestamp;
    private Map<String, Object> metadata;
}
