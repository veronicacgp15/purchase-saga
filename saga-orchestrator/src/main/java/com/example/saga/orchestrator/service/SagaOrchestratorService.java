package com.example.saga.orchestrator.service;

import com.example.saga.common.SagaStep;
import com.example.saga.common.commands.ApproveOrderCommand;
import com.example.saga.common.commands.CancelOrderCommand;
import com.example.saga.common.commands.CreateOrderCommand;
import com.example.saga.common.commands.ProcessPaymentCommand;
import com.example.saga.common.commands.RefundPaymentCommand;
import com.example.saga.common.commands.ReleaseInventoryCommand;
import com.example.saga.common.commands.ReserveInventoryCommand;
import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.dto.PurchaseRequest;
import com.example.saga.common.events.InventoryReleasedEvent;
import com.example.saga.common.events.InventoryReservedEvent;
import com.example.saga.common.events.OrderApprovedEvent;
import com.example.saga.common.events.OrderCancelledEvent;
import com.example.saga.common.events.OrderCreatedEvent;
import com.example.saga.common.events.PaymentFailedEvent;
import com.example.saga.common.events.PaymentProcessedEvent;
import com.example.saga.common.events.PaymentRefundedEvent;
import com.example.saga.orchestrator.domain.SagaInstance;
import com.example.saga.orchestrator.exception.SagaNotFoundException;
import com.example.saga.orchestrator.kafka.SagaCommandProducer;
import com.example.saga.orchestrator.repository.SagaInstanceRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.saga.common.observability.SagaMdc;

import java.util.List;
import java.util.UUID;

@Service
public class SagaOrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(SagaOrchestratorService.class);

    private final SagaInstanceRepository sagaRepository;
    private final SagaCommandProducer commandProducer;
    private final ObjectMapper objectMapper;

    public SagaOrchestratorService(
            SagaInstanceRepository sagaRepository,
            SagaCommandProducer commandProducer,
            ObjectMapper objectMapper) {
        this.sagaRepository = sagaRepository;
        this.commandProducer = commandProducer;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SagaInstance startSaga(PurchaseRequest request) {
        UUID sagaId = UUID.randomUUID();
        SagaMdc.put(sagaId);
        String itemsJson = serializeItems(request.items());
        SagaInstance saga = sagaRepository.save(SagaInstance.pending(sagaId, request, itemsJson));

        commandProducer.sendCreateOrder(new CreateOrderCommand(
                UUID.randomUUID(),
                sagaId,
                request.customerId(),
                request.items()));
        log.info("Saga {} started, sent CreateOrderCommand", sagaId);
        return saga;
    }

    @Transactional(readOnly = true)
    public SagaInstance getSaga(UUID sagaId) {
        return sagaRepository.findById(sagaId)
                .orElseThrow(() -> new SagaNotFoundException(sagaId));
    }

    @Transactional
    public void onOrderCreated(OrderCreatedEvent event) {
        SagaInstance saga = loadSaga(event.sagaId());
        if (saga.isTerminal()) {
            return;
        }
        saga.setOrderId(event.orderId());
        saga.addCompletedStep(SagaStep.ORDER);

        commandProducer.sendReserveInventory(new ReserveInventoryCommand(
                UUID.randomUUID(),
                saga.getSagaId(),
                saga.getOrderId(),
                readItems(saga)));
        log.info("Saga {} order created, sent ReserveInventoryCommand", saga.getSagaId());
    }

    @Transactional
    public void onInventoryReserved(InventoryReservedEvent event) {
        SagaInstance saga = loadSaga(event.sagaId());
        if (shouldSkipForward(saga)) {
            return;
        }
        saga.addCompletedStep(SagaStep.INVENTORY);

        commandProducer.sendProcessPayment(new ProcessPaymentCommand(
                UUID.randomUUID(),
                saga.getSagaId(),
                saga.getOrderId(),
                saga.getCustomerId(),
                saga.getTotalAmount(),
                saga.getPaymentToken()));
        log.info("Saga {} inventory reserved, sent ProcessPaymentCommand", saga.getSagaId());
    }

    @Transactional
    public void onPaymentProcessed(PaymentProcessedEvent event) {
        SagaInstance saga = loadSaga(event.sagaId());
        if (shouldSkipForward(saga)) {
            return;
        }
        saga.setPaymentId(event.paymentId());
        saga.addCompletedStep(SagaStep.PAYMENT);

        commandProducer.sendApproveOrder(new ApproveOrderCommand(
                UUID.randomUUID(),
                saga.getSagaId(),
                saga.getOrderId()));
        log.info("Saga {} payment processed, sent ApproveOrderCommand", saga.getSagaId());
    }

    @Transactional
    public void onPaymentFailed(PaymentFailedEvent event) {
        SagaInstance saga = loadSaga(event.sagaId());
        if (shouldSkipForward(saga)) {
            return;
        }
        saga.markCompensating(SagaStep.PAYMENT, event.reason());
        dispatchCompensation(saga);
        log.warn("Saga {} payment failed, starting compensation: {}", saga.getSagaId(), event.reason());
    }

    @Transactional
    public void onOrderApproved(OrderApprovedEvent event) {
        SagaInstance saga = loadSaga(event.sagaId());
        saga.addCompletedStep(SagaStep.APPROVAL);
        saga.markCompleted();
        log.info("Saga {} completed successfully", saga.getSagaId());
    }

    @Transactional
    public void onInventoryReleased(InventoryReleasedEvent event) {
        SagaInstance saga = loadSaga(event.sagaId());
        if (!saga.isCompensating()) {
            return;
        }
        saga.advanceCompensation();
        dispatchCompensation(saga);
        log.info("Saga {} inventory released during compensation", saga.getSagaId());
    }

    @Transactional
    public void onPaymentRefunded(PaymentRefundedEvent event) {
        SagaInstance saga = loadSaga(event.sagaId());
        if (!saga.isCompensating()) {
            return;
        }
        saga.advanceCompensation();
        dispatchCompensation(saga);
        log.info("Saga {} payment refunded during compensation", saga.getSagaId());
    }

    @Transactional
    public void onOrderCancelled(OrderCancelledEvent event) {
        SagaInstance saga = loadSaga(event.sagaId());
        if (!saga.isCompensating()) {
            return;
        }
        saga.markFailed();
        log.warn("Saga {} compensation finished, saga FAILED", saga.getSagaId());
    }

    private void dispatchCompensation(SagaInstance saga) {
        SagaStep step = saga.getPendingCompensationStep();
        if (step == null) {
            saga.markFailed();
            return;
        }

        UUID eventId = UUID.randomUUID();
        switch (step) {
            case PAYMENT -> commandProducer.sendRefundPayment(new RefundPaymentCommand(
                    eventId, saga.getSagaId(), saga.getOrderId(), saga.getPaymentId()));
            case INVENTORY -> commandProducer.sendReleaseInventory(new ReleaseInventoryCommand(
                    eventId, saga.getSagaId(), saga.getOrderId()));
            case ORDER -> commandProducer.sendCancelOrder(new CancelOrderCommand(
                    eventId, saga.getSagaId(), saga.getOrderId()));
            default -> saga.markFailed();
        }
    }

    private SagaInstance loadSaga(UUID sagaId) {
        return sagaRepository.findById(sagaId)
                .orElseThrow(() -> new SagaNotFoundException(sagaId));
    }

    private boolean shouldSkipForward(SagaInstance saga) {
        return saga.isTerminal() || saga.isCompensating();
    }

    private String serializeItems(List<OrderItemDto> items) {
        try {
            return objectMapper.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to serialize saga items", e);
        }
    }

    private List<OrderItemDto> readItems(SagaInstance saga) {
        try {
            return objectMapper.readValue(saga.getItemsJson(), new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Invalid items JSON for saga " + saga.getSagaId(), e);
        }
    }
}
