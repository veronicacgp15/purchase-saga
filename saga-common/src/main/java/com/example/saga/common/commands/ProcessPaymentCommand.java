package com.example.saga.common.commands;

import com.example.saga.common.validation.SagaValidation;

import java.math.BigDecimal;
import java.util.UUID;

public record ProcessPaymentCommand(
        UUID eventId,
        UUID sagaId,
        UUID orderId,
        UUID customerId,
        BigDecimal amount,
        String paymentToken
) implements SagaCommand {

    public ProcessPaymentCommand {
        eventId = SagaValidation.requireNonNull(eventId, "eventId");
        sagaId = SagaValidation.requireNonNull(sagaId, "sagaId");
        orderId = SagaValidation.requireNonNull(orderId, "orderId");
        customerId = SagaValidation.requireNonNull(customerId, "customerId");
        SagaValidation.requirePositive(amount);
        SagaValidation.requireNonBlank(paymentToken, "paymentToken");
    }
}
