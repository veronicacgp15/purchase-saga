package com.example.saga.inventory.service;

import com.example.saga.common.commands.ReleaseInventoryCommand;
import com.example.saga.common.commands.ReserveInventoryCommand;
import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.events.InventoryReleasedEvent;
import com.example.saga.common.events.InventoryReservedEvent;
import com.example.saga.inventory.domain.Reservation;
import com.example.saga.inventory.domain.Stock;
import com.example.saga.inventory.kafka.InventoryEventProducer;
import com.example.saga.inventory.repository.ReservationRepository;
import com.example.saga.inventory.repository.StockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final StockRepository stockRepository;
    private final ReservationRepository reservationRepository;
    private final IdempotencyService idempotencyService;
    private final InventoryEventProducer eventProducer;

    public InventoryService(
            StockRepository stockRepository,
            ReservationRepository reservationRepository,
            IdempotencyService idempotencyService,
            InventoryEventProducer eventProducer) {
        this.stockRepository = stockRepository;
        this.reservationRepository = reservationRepository;
        this.idempotencyService = idempotencyService;
        this.eventProducer = eventProducer;
    }

    @Transactional
    public void reserveInventory(ReserveInventoryCommand cmd) {
        if (skipIfDuplicate(cmd.eventId())) {
            return;
        }

        for (OrderItemDto item : cmd.items()) {
            Stock stock = requireStock(item.productId());
            stock.decrease(item.quantity());
            stockRepository.save(stock);
            reservationRepository.save(
                    Reservation.active(cmd.sagaId(), cmd.orderId(), item.productId(), item.quantity()));
        }

        idempotencyService.markProcessed(cmd.eventId(), cmd.sagaId());
        eventProducer.publish(new InventoryReservedEvent(cmd.sagaId(), UUID.randomUUID(), cmd.orderId()));
        log.info("Inventory reserved for saga {}", cmd.sagaId());
    }

    @Transactional
    public void releaseInventory(ReleaseInventoryCommand cmd) {
        if (skipIfDuplicate(cmd.eventId())) {
            return;
        }

        List<Reservation> reservations =
                reservationRepository.findBySagaIdAndStatus(cmd.sagaId(), Reservation.Status.ACTIVE);
        for (Reservation reservation : reservations) {
            Stock stock = requireStock(reservation.getProductId());
            stock.increase(reservation.getQuantity());
            stockRepository.save(stock);
            reservation.markReleased();
            reservationRepository.save(reservation);
        }

        idempotencyService.markProcessed(cmd.eventId(), cmd.sagaId());
        eventProducer.publish(new InventoryReleasedEvent(cmd.sagaId(), UUID.randomUUID(), cmd.orderId()));
        log.info("Inventory released for saga {}", cmd.sagaId());
    }

    private boolean skipIfDuplicate(UUID eventId) {
        if (idempotencyService.alreadyProcessed(eventId)) {
            log.info("Duplicate command ignored: {}", eventId);
            return true;
        }
        return false;
    }

    private Stock requireStock(String productId) {
        return stockRepository.findById(productId)
                .orElseThrow(() -> new IllegalStateException("Unknown product: " + productId));
    }
}
