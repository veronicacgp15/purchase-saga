package com.example.saga.common.events;

import java.util.UUID;

public record OrderCreatedEvent(
        UUID sagaId,
        UUID eventId,
        UUID orderId
) implements SagaEvent {
}
