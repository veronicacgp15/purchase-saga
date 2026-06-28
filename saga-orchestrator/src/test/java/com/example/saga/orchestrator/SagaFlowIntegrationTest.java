package com.example.saga.orchestrator;

import com.example.saga.common.SagaStatus;
import com.example.saga.common.SagaStep;
import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.dto.PurchaseRequest;
import com.example.saga.common.events.InventoryReservedEvent;
import com.example.saga.common.events.OrderApprovedEvent;
import com.example.saga.common.events.OrderCreatedEvent;
import com.example.saga.common.events.PaymentFailedEvent;
import com.example.saga.common.events.PaymentProcessedEvent;
import com.example.saga.orchestrator.config.TestSecurityConfig;
import com.example.saga.orchestrator.domain.SagaInstance;
import com.example.saga.orchestrator.service.SagaOrchestratorService;
import com.example.saga.orchestrator.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestSecurityConfig.class)
class SagaFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SagaOrchestratorService orchestratorService;

    @Test
    void happyPath_marksSagaCompleted() {
        SagaInstance saga = orchestratorService.startSaga(sampleRequest("OK"));

        orchestratorService.onOrderCreated(new OrderCreatedEvent(
                saga.getSagaId(), UUID.randomUUID(), UUID.randomUUID()));
        orchestratorService.onInventoryReserved(new InventoryReservedEvent(
                saga.getSagaId(), UUID.randomUUID(), orchestratorService.getSaga(saga.getSagaId()).getOrderId()));
        orchestratorService.onPaymentProcessed(new PaymentProcessedEvent(
                saga.getSagaId(),
                UUID.randomUUID(),
                orchestratorService.getSaga(saga.getSagaId()).getOrderId(),
                UUID.randomUUID()));
        orchestratorService.onOrderApproved(new OrderApprovedEvent(
                saga.getSagaId(),
                UUID.randomUUID(),
                orchestratorService.getSaga(saga.getSagaId()).getOrderId()));

        SagaInstance completed = orchestratorService.getSaga(saga.getSagaId());
        assertThat(completed.getStatus()).isEqualTo(SagaStatus.COMPLETED);
        assertThat(completed.getCompletedStepsList()).contains(
                SagaStep.ORDER, SagaStep.INVENTORY, SagaStep.PAYMENT, SagaStep.APPROVAL);
    }

    @Test
    void paymentFailure_triggersCompensationAndMarksFailed() {
        SagaInstance saga = orchestratorService.startSaga(sampleRequest("FAIL"));
        UUID orderId = UUID.randomUUID();

        orchestratorService.onOrderCreated(new OrderCreatedEvent(saga.getSagaId(), UUID.randomUUID(), orderId));
        orchestratorService.onInventoryReserved(new InventoryReservedEvent(
                saga.getSagaId(), UUID.randomUUID(), orderId));
        orchestratorService.onPaymentFailed(new PaymentFailedEvent(
                saga.getSagaId(), UUID.randomUUID(), orderId, "Payment declined by gateway"));

        SagaInstance compensating = orchestratorService.getSaga(saga.getSagaId());
        assertThat(compensating.getStatus()).isEqualTo(SagaStatus.COMPENSATING);
        assertThat(compensating.getPendingCompensationStep()).isEqualTo(SagaStep.INVENTORY);

        orchestratorService.onInventoryReleased(new com.example.saga.common.events.InventoryReleasedEvent(
                saga.getSagaId(), UUID.randomUUID(), orderId));
        orchestratorService.onOrderCancelled(new com.example.saga.common.events.OrderCancelledEvent(
                saga.getSagaId(), UUID.randomUUID(), orderId));

        SagaInstance failed = orchestratorService.getSaga(saga.getSagaId());
        assertThat(failed.getStatus()).isEqualTo(SagaStatus.FAILED);
    }

    private static PurchaseRequest sampleRequest(String paymentToken) {
        return new PurchaseRequest(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                List.of(new OrderItemDto("PROD-001", 1, new BigDecimal("29.99"))),
                new BigDecimal("29.99"),
                paymentToken);
    }
}
