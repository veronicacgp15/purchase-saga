package com.example.saga.common.commands;

import java.util.UUID;

public sealed interface SagaCommand permits
        CreateOrderCommand,
        ApproveOrderCommand,
        CancelOrderCommand,
        ReserveInventoryCommand,
        ReleaseInventoryCommand,
        ProcessPaymentCommand,
        RefundPaymentCommand {

    UUID eventId();

    UUID sagaId();
}
