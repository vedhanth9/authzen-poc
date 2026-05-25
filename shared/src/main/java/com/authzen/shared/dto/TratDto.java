package com.authzen.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TratDto {
    private String token;
    private String transactionId;
    private long expiresAt;
}
