package com.example.saga.common.commands;

import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.validation.SagaValidation;

import java.util.List;
import java.util.UUID;

public record CreateOrderCommand(
        UUID eventId,
        UUID sagaId,
        UUID customerId,
        List<OrderItemDto> items
) implements SagaCommand {

    public CreateOrderCommand {
        eventId = SagaValidation.requireNonNull(eventId, "eventId");
        sagaId = SagaValidation.requireNonNull(sagaId, "sagaId");
        customerId = SagaValidation.requireNonNull(customerId, "customerId");
        items = SagaValidation.requireNonEmptyItems(items);
    }
}
