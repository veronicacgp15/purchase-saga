package com.example.saga.common;

import java.util.List;
import java.util.Optional;

public enum SagaStep {
    ORDER,
    INVENTORY,
    PAYMENT,
    APPROVAL;

    public Optional<SagaStep> firstCompensationStep(List<SagaStep> completed, SagaStep failurePoint) {
        if (failurePoint == APPROVAL && completed.contains(PAYMENT)) {
            return Optional.of(PAYMENT);
        }
        if (completed.contains(INVENTORY)) {
            return Optional.of(INVENTORY);
        }
        if (completed.contains(ORDER)) {
            return Optional.of(ORDER);
        }
        return Optional.empty();
    }

    public Optional<SagaStep> nextCompensationStep(List<SagaStep> completed) {
        return switch (this) {
            case PAYMENT -> completed.contains(INVENTORY)
                    ? Optional.of(INVENTORY)
                    : Optional.of(ORDER);
            case INVENTORY -> completed.contains(ORDER)
                    ? Optional.of(ORDER)
                    : Optional.empty();
            case ORDER -> Optional.empty();
            default -> Optional.empty();
        };
    }
}
