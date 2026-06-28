package com.example.saga.common.dto;

import com.example.saga.common.validation.SagaValidation;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PurchaseRequest(
        UUID customerId,
        List<OrderItemDto> items,
        BigDecimal totalAmount,
        String paymentToken
) {

    public PurchaseRequest {
        customerId = SagaValidation.requireNonNull(customerId, "customerId");
        items = SagaValidation.requireNonEmptyItems(items);
        SagaValidation.requirePositive(totalAmount);
        SagaValidation.requireNonBlank(paymentToken, "paymentToken");
    }
}
