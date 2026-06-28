package com.example.saga.common.commands;

import com.example.saga.common.validation.SagaValidation;

import java.util.UUID;

public record CancelOrderCommand(
        UUID eventId,
        UUID sagaId,
        UUID orderId
) implements SagaCommand {

    public CancelOrderCommand {
        eventId = SagaValidation.requireNonNull(eventId, "eventId");
        sagaId = SagaValidation.requireNonNull(sagaId, "sagaId");
        orderId = SagaValidation.requireNonNull(orderId, "orderId");
    }
}
