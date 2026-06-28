package com.example.saga.common.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.UUID;

public class OutboxWriter {

    private final OutboxMessageRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxWriter(OutboxMessageRepository repository,
                        ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }
    public void save(
            String aggregateType,
            UUID aggregateId,
            String topic,
            String messageKey,
            Object message) {
        try {
            String eventType = message.getClass().getSimpleName();
            String payload = objectMapper.writeValueAsString(message);
            String headers = "{}";
            OutboxMessage outboxMessage = OutboxMessage.pending(
                    aggregateType,
                    aggregateId,
                    eventType,
                    topic,
                    messageKey,
                    payload,
                    headers);
            repository.save(outboxMessage);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to serialize outbox message", e);
        }
    }
}
