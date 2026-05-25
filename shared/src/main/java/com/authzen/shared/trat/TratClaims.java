package com.authzen.shared.trat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TratClaims {
    private String subject;
    private String transactionId;
    private String originalResource;
    private String originalAction;
    private String scope;
    private String pdpDecisionId;
    private long expiresAt;
}
