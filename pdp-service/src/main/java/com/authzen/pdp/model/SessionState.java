package com.authzen.pdp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionState {
    private String sessionId;
    private String userId;
    private boolean revoked;
    private String revokedReason;
    private long revokedAt;
    private long lastSeen;
}
