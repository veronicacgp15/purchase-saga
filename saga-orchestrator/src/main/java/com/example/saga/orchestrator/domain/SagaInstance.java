package com.example.saga.orchestrator.domain;

import com.example.saga.common.SagaStatus;
import com.example.saga.common.SagaStep;
import com.example.saga.common.dto.PurchaseRequest;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "saga_instances")
public class SagaInstance {

    @Id
    private UUID sagaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SagaStatus status;

    @Enumerated(EnumType.STRING)
    private SagaStep currentStep;

    @Column(nullable = false, length = 255)
    private String completedSteps = "";

    private UUID orderId;
    private UUID customerId;
    private UUID paymentId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    private String paymentToken;

    @Column(columnDefinition = "TEXT")
    private String itemsJson;

    private String failureReason;

    @Enumerated(EnumType.STRING)
    private SagaStep pendingCompensationStep;

    protected SagaInstance() {
    }

    public static SagaInstance pending(UUID sagaId, PurchaseRequest request, String itemsJson) {
        SagaInstance saga = new SagaInstance();
        saga.sagaId = sagaId;
        saga.status = SagaStatus.PENDING;
        saga.currentStep = SagaStep.ORDER;
        saga.customerId = request.customerId();
        saga.totalAmount = request.totalAmount();
        saga.paymentToken = request.paymentToken();
        saga.itemsJson = itemsJson;
        return saga;
    }

    public List<SagaStep> getCompletedStepsList() {
        if (completedSteps == null || completedSteps.isBlank()) {
            return List.of();
        }
        return Arrays.stream(completedSteps.split(","))
                .map(String::trim)
                .filter(step -> !step.isEmpty())
                .map(SagaStep::valueOf)
                .toList();
    }

    public void addCompletedStep(SagaStep step) {
        List<SagaStep> steps = new ArrayList<>(getCompletedStepsList());
        if (!steps.contains(step)) {
            steps.add(step);
        }
        completedSteps = String.join(",", steps.stream().map(Enum::name).toList());
        currentStep = step;
        status = SagaStatus.IN_PROGRESS;
    }

    public void markCompensating(SagaStep failedStep, String reason) {
        status = SagaStatus.COMPENSATING;
        failureReason = reason;
        pendingCompensationStep = failedStep
                .firstCompensationStep(getCompletedStepsList(), failedStep)
                .orElse(null);
    }

    public void advanceCompensation() {
        if (pendingCompensationStep == null) {
            return;
        }
        pendingCompensationStep = pendingCompensationStep
                .nextCompensationStep(getCompletedStepsList())
                .orElse(null);
    }

    public void markCompleted() {
        status = SagaStatus.COMPLETED;
        currentStep = SagaStep.APPROVAL;
    }

    public void markFailed() {
        status = SagaStatus.FAILED;
        pendingCompensationStep = null;
    }

    public boolean isTerminal() {
        return status == SagaStatus.COMPLETED || status == SagaStatus.FAILED;
    }

    public boolean isCompensating() {
        return status == SagaStatus.COMPENSATING;
    }

    public UUID getSagaId() {
        return sagaId;
    }

    public SagaStatus getStatus() {
        return status;
    }

    public SagaStep getCurrentStep() {
        return currentStep;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public void setOrderId(UUID orderId) {
        this.orderId = orderId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(UUID paymentId) {
        this.paymentId = paymentId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getPaymentToken() {
        return paymentToken;
    }

    public String getItemsJson() {
        return itemsJson;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public SagaStep getPendingCompensationStep() {
        return pendingCompensationStep;
    }
}
