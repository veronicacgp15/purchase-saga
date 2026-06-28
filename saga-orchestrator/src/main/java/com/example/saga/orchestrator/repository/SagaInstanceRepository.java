package com.example.saga.orchestrator.repository;

import com.example.saga.orchestrator.domain.SagaInstance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SagaInstanceRepository extends JpaRepository<SagaInstance, UUID> {
}
