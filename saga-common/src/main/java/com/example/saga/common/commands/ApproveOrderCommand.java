package com.example.saga.common.commands;

import com.example.saga.common.validation.SagaValidation;

import java.util.UUID;

public record ApproveOrderCommand(
        UUID eventId,
        UUID sagaId,
        UUID orderId
) implements SagaCommand {

    public ApproveOrderCommand {
        eventId = SagaValidation.requireNonNull(eventId, "eventId");
        sagaId = SagaValidation.requireNonNull(sagaId, "sagaId");
        orderId = SagaValidation.requireNonNull(orderId, "orderId");
    }
}
