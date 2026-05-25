package com.authzen.ssf.store;

import com.authzen.ssf.model.ReceiverRegistration;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class ReceiverStore {

    private final CopyOnWriteArrayList<ReceiverRegistration> receivers = new CopyOnWriteArrayList<>();

    public void add(ReceiverRegistration registration) {
        receivers.removeIf(r -> r.getReceiverId().equals(registration.getReceiverId()));
        receivers.add(registration);
    }

    public void remove(String receiverId) {
        receivers.removeIf(r -> r.getReceiverId().equals(receiverId));
    }

    public List<ReceiverRegistration> getAll() {
        return new ArrayList<>(receivers);
    }

    public boolean exists(String receiverId) {
        return receivers.stream().anyMatch(r -> r.getReceiverId().equals(receiverId));
    }
}
