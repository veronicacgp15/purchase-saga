package com.example.saga.orchestrator.kafka;

import com.example.saga.common.KafkaTopics;
import com.example.saga.common.events.InventoryReleasedEvent;
import com.example.saga.common.events.InventoryReservedEvent;
import com.example.saga.common.events.OrderApprovedEvent;
import com.example.saga.common.events.OrderCancelledEvent;
import com.example.saga.common.events.OrderCreatedEvent;
import com.example.saga.common.events.PaymentFailedEvent;
import com.example.saga.common.events.PaymentProcessedEvent;
import com.example.saga.common.events.PaymentRefundedEvent;
import com.example.saga.common.events.SagaEvent;
import com.example.saga.orchestrator.service.SagaOrchestratorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SagaEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(SagaEventConsumer.class);

    private final SagaOrchestratorService orchestratorService;

    public SagaEventConsumer(SagaOrchestratorService orchestratorService) {
        this.orchestratorService = orchestratorService;
    }

    @KafkaListener(topics = KafkaTopics.EVT_ORDER, groupId = "saga-orchestrator")
    public void onOrderEvent(SagaEvent event) {
        log.debug("Received order event: {}", event.getClass().getSimpleName());
        switch (event) {
            case OrderCreatedEvent e -> orchestratorService.onOrderCreated(e);
            case OrderApprovedEvent e -> orchestratorService.onOrderApproved(e);
            case OrderCancelledEvent e -> orchestratorService.onOrderCancelled(e);
            default -> log.warn("Unhandled order event: {}", event);
        }
    }

    @KafkaListener(topics = KafkaTopics.EVT_INVENTORY, groupId = "saga-orchestrator")
    public void onInventoryEvent(SagaEvent event) {
        log.debug("Received inventory event: {}", event.getClass().getSimpleName());
        switch (event) {
            case InventoryReservedEvent e -> orchestratorService.onInventoryReserved(e);
            case InventoryReleasedEvent e -> orchestratorService.onInventoryReleased(e);
            default -> log.warn("Unhandled inventory event: {}", event);
        }
    }

    @KafkaListener(topics = KafkaTopics.EVT_PAYMENT, groupId = "saga-orchestrator")
    public void onPaymentEvent(SagaEvent event) {
        log.debug("Received payment event: {}", event.getClass().getSimpleName());
        switch (event) {
            case PaymentProcessedEvent e -> orchestratorService.onPaymentProcessed(e);
            case PaymentFailedEvent e -> orchestratorService.onPaymentFailed(e);
            case PaymentRefundedEvent e -> orchestratorService.onPaymentRefunded(e);
            default -> log.warn("Unhandled payment event: {}", event);
        }
    }
}
