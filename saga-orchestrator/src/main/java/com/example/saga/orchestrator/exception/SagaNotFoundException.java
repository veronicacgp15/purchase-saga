package com.example.saga.orchestrator.exception;

import java.util.UUID;

public final class SagaNotFoundException extends RuntimeException {

    private final UUID sagaId;

    public SagaNotFoundException(UUID sagaId) {
        super("Saga not found: " + sagaId);
        this.sagaId = sagaId;
    }

    public UUID sagaId() {
        return sagaId;
    }
}
