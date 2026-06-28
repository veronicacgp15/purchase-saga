package com.example.saga.common.commands;

import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.validation.SagaValidation;

import java.util.List;
import java.util.UUID;

public record ReserveInventoryCommand(
        UUID eventId,
        UUID sagaId,
        UUID orderId,
        List<OrderItemDto> items
) implements SagaCommand {

    public ReserveInventoryCommand {
        eventId = SagaValidation.requireNonNull(eventId, "eventId");
        sagaId = SagaValidation.requireNonNull(sagaId, "sagaId");
        orderId = SagaValidation.requireNonNull(orderId, "orderId");
        items = SagaValidation.requireNonEmptyItems(items);
    }
}
