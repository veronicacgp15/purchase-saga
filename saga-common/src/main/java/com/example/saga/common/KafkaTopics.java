package com.example.saga.common;

public final class KafkaTopics {

    public static final String CMD_ORDER_CREATE = "saga.commands.order.create";
    public static final String CMD_ORDER_APPROVE = "saga.commands.order.approve";
    public static final String CMD_ORDER_CANCEL = "saga.commands.order.cancel";
    public static final String CMD_INVENTORY_RESERVE = "saga.commands.inventory.reserve";
    public static final String CMD_INVENTORY_RELEASE = "saga.commands.inventory.release";
    public static final String CMD_PAYMENT_PROCESS = "saga.commands.payment.process";
    public static final String CMD_PAYMENT_REFUND = "saga.commands.payment.refund";

    public static final String EVT_ORDER = "saga.events.order";
    public static final String EVT_INVENTORY = "saga.events.inventory";
    public static final String EVT_PAYMENT = "saga.events.payment";

    private KafkaTopics() {
    }
}
