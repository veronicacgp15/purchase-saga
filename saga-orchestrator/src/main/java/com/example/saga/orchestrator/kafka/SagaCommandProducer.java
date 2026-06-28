package com.example.saga.orchestrator.kafka;

import com.example.saga.common.KafkaTopics;
import com.example.saga.common.commands.ApproveOrderCommand;
import com.example.saga.common.commands.CancelOrderCommand;
import com.example.saga.common.commands.CreateOrderCommand;
import com.example.saga.common.commands.ProcessPaymentCommand;
import com.example.saga.common.commands.RefundPaymentCommand;
import com.example.saga.common.commands.ReleaseInventoryCommand;
import com.example.saga.common.commands.ReserveInventoryCommand;
import com.example.saga.common.commands.SagaCommand;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class SagaCommandProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public SagaCommandProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendCreateOrder(CreateOrderCommand cmd) {
        send(cmd);
    }

    public void sendReserveInventory(ReserveInventoryCommand cmd) {
        send(cmd);
    }

    public void sendProcessPayment(ProcessPaymentCommand cmd) {
        send(cmd);
    }

    public void sendApproveOrder(ApproveOrderCommand cmd) {
        send(cmd);
    }

    public void sendReleaseInventory(ReleaseInventoryCommand cmd) {
        send(cmd);
    }

    public void sendCancelOrder(CancelOrderCommand cmd) {
        send(cmd);
    }

    public void sendRefundPayment(RefundPaymentCommand cmd) {
        send(cmd);
    }

    private void send(SagaCommand command) {
        String topic = switch (command) {
            case CreateOrderCommand ignored -> KafkaTopics.CMD_ORDER_CREATE;
            case ApproveOrderCommand ignored -> KafkaTopics.CMD_ORDER_APPROVE;
            case CancelOrderCommand ignored -> KafkaTopics.CMD_ORDER_CANCEL;
            case ReserveInventoryCommand ignored -> KafkaTopics.CMD_INVENTORY_RESERVE;
            case ReleaseInventoryCommand ignored -> KafkaTopics.CMD_INVENTORY_RELEASE;
            case ProcessPaymentCommand ignored -> KafkaTopics.CMD_PAYMENT_PROCESS;
            case RefundPaymentCommand ignored -> KafkaTopics.CMD_PAYMENT_REFUND;
        };
        kafkaTemplate.send(topic, command.sagaId().toString(), command);
    }
}
