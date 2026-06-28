package com.example.saga.payment.kafka;

import com.example.saga.common.KafkaTopics;
import com.example.saga.common.commands.ProcessPaymentCommand;
import com.example.saga.common.commands.RefundPaymentCommand;
import com.example.saga.payment.service.PaymentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentCommandConsumer {

    private final PaymentService paymentService;

    public PaymentCommandConsumer(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @KafkaListener(
            topics = KafkaTopics.CMD_PAYMENT_PROCESS,
            groupId = "payment-service",
            containerFactory = "processPaymentKafkaListenerContainerFactory")
    public void handleProcess(ProcessPaymentCommand cmd) {
        paymentService.processPayment(cmd);
    }

    @KafkaListener(
            topics = KafkaTopics.CMD_PAYMENT_REFUND,
            groupId = "payment-service",
            containerFactory = "refundPaymentKafkaListenerContainerFactory")
    public void handleRefund(RefundPaymentCommand cmd) {
        paymentService.refundPayment(cmd);
    }
}
