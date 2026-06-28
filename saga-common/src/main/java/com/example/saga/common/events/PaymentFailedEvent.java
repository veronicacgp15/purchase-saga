package com.example.saga.common.events;

import java.util.UUID;

public record PaymentFailedEvent(
        UUID sagaId,
        UUID eventId,
        UUID orderId,
        String reason
) implements SagaEvent {
}
