package com.authzen.gateway.store;

import com.authzen.gateway.model.GatewayRequestLog;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

@Component
public class RequestLogStore {

    private static final int MAX = 200;
    private final Deque<GatewayRequestLog> log = new ArrayDeque<>();

    public synchronized void add(GatewayRequestLog entry) {
        log.addFirst(entry);
        if (log.size() > MAX) log.removeLast();
    }

    public synchronized List<GatewayRequestLog> getAll() {
        return new ArrayList<>(log);
    }
}
