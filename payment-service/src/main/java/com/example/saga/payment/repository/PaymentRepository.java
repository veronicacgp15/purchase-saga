package com.example.saga.payment.repository;

import com.example.saga.payment.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findBySagaIdAndStatus(UUID sagaId, Payment.Status status);
}
