package com.authzen.gateway.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GatewayRequestLog {
    private String requestId;
    private String method;
    private String path;
    private String userId;
    private String sessionId;
    private String pdpDecision;
    private String pdpDecisionId;
    private String tratToken;
    private int responseStatus;
    private long timestamp;
    private long latencyMs;
}
