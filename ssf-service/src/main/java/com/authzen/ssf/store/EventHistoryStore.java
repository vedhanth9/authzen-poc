package com.authzen.ssf.store;

import com.authzen.shared.dto.CaepEventDto;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

@Component
public class EventHistoryStore {

    private static final int MAX = 100;
    private final Deque<CaepEventDto> history = new ArrayDeque<>();
    private long totalPublished = 0;

    public synchronized void add(CaepEventDto event) {
        history.addFirst(event);
        if (history.size() > MAX) history.removeLast();
        totalPublished++;
    }

    public synchronized List<CaepEventDto> getAll() {
        return new ArrayList<>(history);
    }

    public long getTotalPublished() {
        return totalPublished;
    }
}
