package com.example.saga.common.outbox;

import jakarta.persistence.*;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name ="outbox_message")
public class OutboxMessage {

    @Id
    private UUID id;

    private String aggregateType;

    private UUID aggregateId;

    private String eventType;

    private String topic;

    private String messageKey;

    @Column(columnDefinition = "jsonb", nullable = false)
    private String payload;

    @Column(columnDefinition = "jsonb", nullable = false)
    private String headers;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OutboxStatus status;

    private int attempts;

    private Instant nextAttemptAt;

    private String lockedBy;

    private Instant lockedUntil;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant publishedAt;

    @Column(length = 1000)
    private String lastError;

    protected OutboxMessage() {
    }

    private OutboxMessage(
            UUID id,
            String aggregateType,
            UUID aggregateId,
            String eventType,
            String topic,
            String messageKey,
            String payload,
            String headers) {
        this.id = id;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.topic = topic;
        this.messageKey = messageKey;
        this.payload = payload;
        this.headers = headers;
        this.status = OutboxStatus.PENDING;
        this.attempts = 0;
        this.createdAt = Instant.now();
        this.nextAttemptAt = Instant.now();
    }

    public static OutboxMessage pending(
            String aggregateType,
            UUID aggregateId,
            String eventType,
            String topic,
            String messageKey,
            String payload,
            String headers) {
        return new OutboxMessage(
                UUID.randomUUID(),
                aggregateType,
                aggregateId,
                eventType,
                topic,
                messageKey,
                payload,
                headers);
    }

    public void markPublished() {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.lastError = null;
    }
    public void markForRetry(String error) {
        this.attempts++;
        this.lastError = error;
        this.status = OutboxStatus.PENDING;
        this.nextAttemptAt = Instant.now().plus(retryBackoff());
    }
    public void markFailed(String error) {
        this.attempts++;
        this.lastError = error;
        this.status = OutboxStatus.FAILED;
    }
    private Duration retryBackoff() {
        return switch (attempts) {
            case 1 -> Duration.ofSeconds(5);
            case 2 -> Duration.ofSeconds(15);
            case 3 -> Duration.ofSeconds(30);
            default -> Duration.ofMinutes(1);
        };
    }
    public UUID getId() { return id; }
    public String getEventType() { return eventType; }
    public String getTopic() { return topic; }
    public String getMessageKey() { return messageKey; }
    public String getPayload() { return payload; }
    public int getAttempts() { return attempts; }
    public OutboxStatus getStatus() { return status; }

}
