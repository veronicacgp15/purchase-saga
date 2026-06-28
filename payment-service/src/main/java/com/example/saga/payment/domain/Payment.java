package com.example.saga.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {

    public enum Status {
        PROCESSED,
        FAILED,
        REFUNDED
    }

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID sagaId;

    @Column(nullable = false)
    private UUID orderId;

    @Column(nullable = false)
    private UUID customerId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    private String failureReason;

    protected Payment() {
    }

    public static Payment processed(UUID sagaId, UUID orderId, UUID customerId, BigDecimal amount) {
        Payment payment = new Payment();
        payment.id = UUID.randomUUID();
        payment.sagaId = sagaId;
        payment.orderId = orderId;
        payment.customerId = customerId;
        payment.amount = amount;
        payment.status = Status.PROCESSED;
        return payment;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSagaId() {
        return sagaId;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public Status getStatus() {
        return status;
    }

    public void markRefunded() {
        if (!canRefund()) {
            throw new IllegalStateException("Payment cannot be refunded from status " + status);
        }
        status = Status.REFUNDED;
    }

    public boolean canRefund() {
        return status == Status.PROCESSED;
    }
}
