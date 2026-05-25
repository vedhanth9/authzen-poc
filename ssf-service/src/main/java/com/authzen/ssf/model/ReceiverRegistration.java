package com.authzen.ssf.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReceiverRegistration {
    private String receiverId;
    private String callbackUrl;
    private List<String> eventTypes;
    private long registeredAt;
}
