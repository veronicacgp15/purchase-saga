package com.example.saga.common.dto;

import com.example.saga.common.validation.SagaValidation;

import java.math.BigDecimal;

public record OrderItemDto(String productId, int quantity, BigDecimal unitPrice) {

    public OrderItemDto {
        SagaValidation.requireNonBlank(productId, "productId");
        SagaValidation.requirePositive(quantity);
        SagaValidation.requirePositive(unitPrice);
    }
}
