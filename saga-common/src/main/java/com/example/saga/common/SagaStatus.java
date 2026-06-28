package com.example.saga.common;

public enum SagaStatus {
    PENDING,
    IN_PROGRESS,
    COMPENSATING,
    COMPLETED,
    FAILED
}
