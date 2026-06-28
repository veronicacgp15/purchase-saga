package com.example.saga.common.outbox;

import com.example.saga.common.commands.*;
import com.example.saga.common.events.*;

import java.util.Map;

public class OutboxTypeRegistry {

    private final Map<String, Class<?>> types = Map.ofEntries(
            Map.entry("CreateOrderCommand", CreateOrderCommand.class),
            Map.entry("ApproveOrderCommand", ApproveOrderCommand.class),
            Map.entry("CancelOrderCommand", CancelOrderCommand.class),
            Map.entry("ReserveInventoryCommand", ReserveInventoryCommand.class),
            Map.entry("ReleaseInventoryCommand", ReleaseInventoryCommand.class),
            Map.entry("ProcessPaymentCommand", ProcessPaymentCommand.class),
            Map.entry("RefundPaymentCommand", RefundPaymentCommand.class),
            Map.entry("OrderCreatedEvent", OrderCreatedEvent.class),
            Map.entry("OrderApprovedEvent", OrderApprovedEvent.class),
            Map.entry("OrderCancelledEvent", OrderCancelledEvent.class),
            Map.entry("InventoryReservedEvent", InventoryReservedEvent.class),
            Map.entry("InventoryReleasedEvent", InventoryReleasedEvent.class),
            Map.entry("PaymentProcessedEvent", PaymentProcessedEvent.class),
            Map.entry("PaymentFailedEvent", PaymentFailedEvent.class),
            Map.entry("PaymentRefundedEvent", PaymentRefundedEvent.class)
    );
    public Class<?> resolve(String eventType) {
        Class<?> clazz = types.get(eventType);
        if (clazz == null) {
            throw new IllegalStateException("Unknown outbox event type: " + eventType);
        }
        return clazz;
    }
}
