package com.example.saga.common.events;

import java.util.UUID;

public record PaymentProcessedEvent(
        UUID sagaId,
        UUID eventId,
        UUID orderId,
        UUID paymentId
) implements SagaEvent {
}
