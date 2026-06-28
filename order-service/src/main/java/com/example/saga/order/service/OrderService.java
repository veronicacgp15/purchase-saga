package com.example.saga.order.service;

import com.example.saga.common.commands.ApproveOrderCommand;
import com.example.saga.common.commands.CancelOrderCommand;
import com.example.saga.common.commands.CreateOrderCommand;
import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.events.OrderApprovedEvent;
import com.example.saga.common.events.OrderCancelledEvent;
import com.example.saga.common.events.OrderCreatedEvent;
import com.example.saga.order.domain.Order;
import com.example.saga.order.kafka.OrderEventProducer;
import com.example.saga.order.repository.OrderRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final IdempotencyService idempotencyService;
    private final OrderEventProducer eventProducer;
    private final ObjectMapper objectMapper;

    public OrderService(
            OrderRepository orderRepository,
            IdempotencyService idempotencyService,
            OrderEventProducer eventProducer,
            ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.idempotencyService = idempotencyService;
        this.eventProducer = eventProducer;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void createOrder(CreateOrderCommand cmd) {
        if (skipIfDuplicate(cmd.eventId())) {
            return;
        }

        UUID orderId = UUID.randomUUID();
        BigDecimal total = calculateTotal(cmd.items());
        String itemsJson = serializeItems(cmd.items());

        Order order = Order.pending(orderId, cmd.sagaId(), cmd.customerId(), total, itemsJson);
        orderRepository.save(order);
        idempotencyService.markProcessed(cmd.eventId(), cmd.sagaId());

        eventProducer.publish(new OrderCreatedEvent(cmd.sagaId(), UUID.randomUUID(), orderId));
        log.info("Order {} created for saga {}", orderId, cmd.sagaId());
    }

    @Transactional
    public void approveOrder(ApproveOrderCommand cmd) {
        if (skipIfDuplicate(cmd.eventId())) {
            return;
        }

        Order order = requireOrder(cmd.orderId());
        order.approve();
        orderRepository.save(order);

        idempotencyService.markProcessed(cmd.eventId(), cmd.sagaId());
        eventProducer.publish(new OrderApprovedEvent(cmd.sagaId(), UUID.randomUUID(), cmd.orderId()));
        log.info("Order {} approved for saga {}", cmd.orderId(), cmd.sagaId());
    }

    @Transactional
    public void cancelOrder(CancelOrderCommand cmd) {
        if (skipIfDuplicate(cmd.eventId())) {
            return;
        }

        Order order = requireOrder(cmd.orderId());
        order.cancel();
        orderRepository.save(order);

        idempotencyService.markProcessed(cmd.eventId(), cmd.sagaId());
        eventProducer.publish(new OrderCancelledEvent(cmd.sagaId(), UUID.randomUUID(), cmd.orderId()));
        log.info("Order {} cancelled for saga {}", cmd.orderId(), cmd.sagaId());
    }

    private boolean skipIfDuplicate(UUID eventId) {
        if (idempotencyService.alreadyProcessed(eventId)) {
            log.info("Duplicate command ignored: {}", eventId);
            return true;
        }
        return false;
    }

    private Order requireOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found: " + orderId));
    }

    private String serializeItems(List<OrderItemDto> items) {
        try {
            return objectMapper.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to serialize order items", e);
        }
    }

    private BigDecimal calculateTotal(List<OrderItemDto> items) {
        return items.stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
