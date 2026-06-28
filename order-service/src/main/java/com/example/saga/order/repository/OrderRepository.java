package com.example.saga.order.repository;

import com.example.saga.order.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findBySagaId(UUID sagaId);
}
