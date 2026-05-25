package com.authzen.ssf.service;

import com.authzen.shared.dto.CaepEventDto;
import com.authzen.ssf.model.ReceiverRegistration;
import com.authzen.ssf.store.ReceiverStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class EventDispatchService {

    private static final Logger log = LoggerFactory.getLogger(EventDispatchService.class);

    private final ReceiverStore receiverStore;
    private final RestTemplate restTemplate;

    public EventDispatchService(ReceiverStore receiverStore, RestTemplate restTemplate) {
        this.receiverStore = receiverStore;
        this.restTemplate = restTemplate;
    }

    public void dispatch(CaepEventDto event) {
        List<ReceiverRegistration> receivers = receiverStore.getAll();
        for (ReceiverRegistration receiver : receivers) {
            if (!matches(receiver, event.getEventType())) continue;
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<CaepEventDto> request = new HttpEntity<>(event, headers);
                restTemplate.postForEntity(receiver.getCallbackUrl(), request, String.class);
                log.info("[SSF] Event dispatched to {} → {}", receiver.getReceiverId(), receiver.getCallbackUrl());
            } catch (Exception e) {
                log.warn("[SSF] Failed to dispatch to {}: {}", receiver.getReceiverId(), e.getMessage());
            }
        }
    }

    private boolean matches(ReceiverRegistration receiver, String eventType) {
        List<String> types = receiver.getEventTypes();
        return types != null && (types.contains("*") || types.contains(eventType));
    }
}
