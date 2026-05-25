package com.authzen.shared.trat;

public class TratExpiredException extends RuntimeException {
    public TratExpiredException(String message) {
        super(message);
    }
}
