package com.example.saga.common.events;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = OrderCreatedEvent.class, name = "ORDER_CREATED"),
        @JsonSubTypes.Type(value = OrderApprovedEvent.class, name = "ORDER_APPROVED"),
        @JsonSubTypes.Type(value = OrderCancelledEvent.class, name = "ORDER_CANCELLED"),
        @JsonSubTypes.Type(value = InventoryReservedEvent.class, name = "INVENTORY_RESERVED"),
        @JsonSubTypes.Type(value = InventoryReleasedEvent.class, name = "INVENTORY_RELEASED"),
        @JsonSubTypes.Type(value = PaymentProcessedEvent.class, name = "PAYMENT_PROCESSED"),
        @JsonSubTypes.Type(value = PaymentFailedEvent.class, name = "PAYMENT_FAILED"),
        @JsonSubTypes.Type(value = PaymentRefundedEvent.class, name = "PAYMENT_REFUNDED")
})
public sealed interface SagaEvent permits
        OrderCreatedEvent,
        OrderApprovedEvent,
        OrderCancelledEvent,
        InventoryReservedEvent,
        InventoryReleasedEvent,
        PaymentProcessedEvent,
        PaymentFailedEvent,
        PaymentRefundedEvent {

    UUID sagaId();

    UUID eventId();
}
