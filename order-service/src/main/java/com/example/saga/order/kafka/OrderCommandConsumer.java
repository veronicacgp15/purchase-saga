package com.example.saga.order.kafka;

import com.example.saga.common.KafkaTopics;
import com.example.saga.common.commands.ApproveOrderCommand;
import com.example.saga.common.commands.CancelOrderCommand;
import com.example.saga.common.commands.CreateOrderCommand;
import com.example.saga.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCommandConsumer {

    private final OrderService orderService;

    public OrderCommandConsumer(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(
            topics = KafkaTopics.CMD_ORDER_CREATE,
            groupId = "order-service",
            containerFactory = "createOrderKafkaListenerContainerFactory")
    public void handleCreateOrder(CreateOrderCommand cmd) {
        orderService.createOrder(cmd);
    }

    @KafkaListener(
            topics = KafkaTopics.CMD_ORDER_APPROVE,
            groupId = "order-service",
            containerFactory = "approveOrderKafkaListenerContainerFactory")
    public void handleApproveOrder(ApproveOrderCommand cmd) {
        orderService.approveOrder(cmd);
    }

    @KafkaListener(
            topics = KafkaTopics.CMD_ORDER_CANCEL,
            groupId = "order-service",
            containerFactory = "cancelOrderKafkaListenerContainerFactory")
    public void handleCancelOrder(CancelOrderCommand cmd) {
        orderService.cancelOrder(cmd);
    }
}
