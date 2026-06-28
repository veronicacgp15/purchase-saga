package com.example.saga.inventory.repository;

import com.example.saga.inventory.domain.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    List<Reservation> findBySagaIdAndStatus(UUID sagaId, Reservation.Status status);
}
