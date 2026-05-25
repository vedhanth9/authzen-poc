package com.authzen.pdp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DecisionLogEntry {
    private String decisionId;
    private String transactionId;
    private String userId;
    private String resource;
    private String action;
    private String decision;
    private String matchedPolicy;
    private String reason;
    private long timestamp;
}
