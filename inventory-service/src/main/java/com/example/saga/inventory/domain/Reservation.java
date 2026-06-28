package com.example.saga.inventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "reservations")
public class Reservation {

    public enum Status {
        ACTIVE,
        RELEASED
    }

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID sagaId;

    @Column(nullable = false)
    private UUID orderId;

    @Column(nullable = false)
    private String productId;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    protected Reservation() {
    }

    public static Reservation active(UUID sagaId, UUID orderId, String productId, int quantity) {
        Reservation reservation = new Reservation();
        reservation.id = UUID.randomUUID();
        reservation.sagaId = sagaId;
        reservation.orderId = orderId;
        reservation.productId = productId;
        reservation.quantity = quantity;
        reservation.status = Status.ACTIVE;
        return reservation;
    }

    public UUID getSagaId() {
        return sagaId;
    }

    public String getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public Status getStatus() {
        return status;
    }

    public void markReleased() {
        status = Status.RELEASED;
    }
}
