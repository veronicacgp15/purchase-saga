package com.example.saga.common.events;

import java.util.UUID;

public record PaymentRefundedEvent(
        UUID sagaId,
        UUID eventId,
        UUID orderId,
        UUID paymentId
) implements SagaEvent {
}
