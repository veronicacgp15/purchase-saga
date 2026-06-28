package com.example.saga.common.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final int MAX_ATTEMPTS = 5;

    private final OutboxMessageRepository repository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final OutboxTypeRegistry typeRegistry;

    public OutboxPublisher(
            OutboxMessageRepository repository,
            @Qualifier("outboxKafkaTemplate") KafkaTemplate<String, Object> kafkaTemplate,
            ObjectMapper objectMapper,
            OutboxTypeRegistry typeRegistry) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.typeRegistry = typeRegistry;
    }

    @Scheduled(fixedDelayString = "${outbox.publisher.fixed-delay:2000}")
    @Transactional
    public void publishPending() {
        var pendingMessages = repository.findPending(
                OutboxStatus.PENDING,
                Instant.now(),
                PageRequest.of(0, 50));

        // Salida temprana si no hay mensajes, ahorra recursos
        if (pendingMessages.isEmpty()) {
            return;
        }

        // 1. Transformamos cada mensaje en una promesa de publicación (CompletableFuture)
        var futures = pendingMessages.stream()
                .map(this::publishOneAsync)
                .toArray(CompletableFuture[]::new);

        // 2. Esperamos a que todas las publicaciones terminen en paralelo
        // Esto mantiene abierta la transacción de base de datos solo el tiempo estrictamente necesario
        CompletableFuture.allOf(futures).join();
    }

    private CompletableFuture<Void> publishOneAsync(OutboxMessage message) {
        try {
            Class<?> clazz = typeRegistry.resolve(message.getEventType());
            Object payload = objectMapper.readValue(message.getPayload(), clazz);

            // Retornamos el CompletableFuture nativo de KafkaTemplate
            return kafkaTemplate.send(message.getTopic(), message.getMessageKey(), payload)
                    .thenAccept(result -> {
                        // Éxito: marcamos como publicado
                        message.markPublished();
                        log.info("Outbox message {} published to topic {}", message.getId(), message.getTopic());
                    })
                    .exceptionally(ex -> {
                        // Error de red/Kafka: manejamos el fallo
                        handleFailure(message, ex.getMessage());
                        return null; // Evitamos que la excepción rompa el CompletableFuture.allOf()
                    });

        } catch (Exception e) {
            // Error de serialización (Jackson) o resolución de tipo
            handleFailure(message, e.getMessage());
            return CompletableFuture.completedFuture(null);
        }
    }

    private void handleFailure(OutboxMessage message, String error) {
        if (message.getAttempts() + 1 >= MAX_ATTEMPTS) {
            message.markFailed(error);
            log.error("Outbox message {} marked FAILED after {} attempts", message.getId(), message.getAttempts());
        } else {
            message.markForRetry(error);
            log.warn("Outbox message {} will be retried (attempt {})", message.getId(), message.getAttempts());
        }
    }
}
