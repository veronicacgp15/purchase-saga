package com.example.saga.common.validation;

import com.example.saga.common.dto.OrderItemDto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class SagaValidation {

    private SagaValidation() {
    }

    public static UUID requireNonNull(UUID value, String fieldName) {
        return java.util.Objects.requireNonNull(value, fieldName + " must not be null");
    }

    public static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
    }

    public static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }

    public static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }

    public static List<OrderItemDto> requireNonEmptyItems(List<OrderItemDto> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("items must not be empty");
        }
        return List.copyOf(items);
    }
}
