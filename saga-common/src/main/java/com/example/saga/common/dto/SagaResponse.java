package com.example.saga.common.dto;

import com.example.saga.common.SagaStatus;

import java.util.UUID;

public record SagaResponse(UUID sagaId, SagaStatus status) {
}
