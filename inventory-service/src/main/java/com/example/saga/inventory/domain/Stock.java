package com.example.saga.inventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "stock")
public class Stock {

    @Id
    private String productId;

    @Column(nullable = false)
    private int availableQuantity;

    protected Stock() {
    }

    public Stock(String productId, int availableQuantity) {
        this.productId = productId;
        this.availableQuantity = availableQuantity;
    }

    public String getProductId() {
        return productId;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public void decrease(int quantity) {
        if (availableQuantity < quantity) {
            throw new IllegalStateException("Insufficient stock for product " + productId);
        }
        availableQuantity -= quantity;
    }

    public void increase(int quantity) {
        availableQuantity += quantity;
    }
}
