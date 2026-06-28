package com.example.saga.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID sagaId;

    @Column(nullable = false)
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Column(columnDefinition = "TEXT")
    private String itemsJson;

    protected Order() {
    }

    public static Order pending(UUID id, UUID sagaId, UUID customerId, BigDecimal totalAmount, String itemsJson) {
        Order order = new Order();
        order.id = id;
        order.sagaId = sagaId;
        order.customerId = customerId;
        order.status = OrderStatus.PENDING;
        order.totalAmount = totalAmount;
        order.itemsJson = itemsJson;
        return order;
    }

    public void approve() {
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("Only pending orders can be approved");
        }
        status = OrderStatus.APPROVED;
    }

    public void cancel() {
        if (status == OrderStatus.CANCELLED) {
            return;
        }
        status = OrderStatus.CANCELLED;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSagaId() {
        return sagaId;
    }

    public OrderStatus getStatus() {
        return status;
    }
}
