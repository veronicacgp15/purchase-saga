package com.example.saga.inventory.service;

import com.example.saga.inventory.domain.ProcessedEvent;
import com.example.saga.inventory.repository.ProcessedEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class IdempotencyService {

    private final ProcessedEventRepository repository;

    public IdempotencyService(ProcessedEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public boolean alreadyProcessed(UUID eventId) {
        return repository.existsById(eventId);
    }

    @Transactional
    public void markProcessed(UUID eventId, UUID sagaId) {
        repository.save(new ProcessedEvent(eventId, sagaId));
    }
}
