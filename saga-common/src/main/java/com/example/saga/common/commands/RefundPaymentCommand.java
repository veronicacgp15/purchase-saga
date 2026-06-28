package com.example.saga.common.commands;

import com.example.saga.common.validation.SagaValidation;

import java.util.UUID;

public record RefundPaymentCommand(
        UUID eventId,
        UUID sagaId,
        UUID orderId,
        UUID paymentId
) implements SagaCommand {

    public RefundPaymentCommand {
        eventId = SagaValidation.requireNonNull(eventId, "eventId");
        sagaId = SagaValidation.requireNonNull(sagaId, "sagaId");
        orderId = SagaValidation.requireNonNull(orderId, "orderId");
        paymentId = SagaValidation.requireNonNull(paymentId, "paymentId");
    }
}
