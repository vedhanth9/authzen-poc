package com.authzen.pdp.store;

import com.authzen.pdp.model.DecisionLogEntry;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

@Component
public class DecisionLog {

    private static final int MAX = 200;
    private final Deque<DecisionLogEntry> log = new ArrayDeque<>();

    public synchronized void add(DecisionLogEntry entry) {
        log.addFirst(entry);
        if (log.size() > MAX) log.removeLast();
    }

    public synchronized List<DecisionLogEntry> getAll() {
        return new ArrayList<>(log);
    }
}
