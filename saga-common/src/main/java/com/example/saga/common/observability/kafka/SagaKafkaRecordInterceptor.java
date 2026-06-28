package com.example.saga.common.observability.kafka;

import com.example.saga.common.commands.SagaCommand;
import com.example.saga.common.events.SagaEvent;
import com.example.saga.common.observability.SagaMdc;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.listener.RecordInterceptor;
import org.springframework.lang.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

public class SagaKafkaRecordInterceptor<K, V> implements RecordInterceptor<K, V> {

    private static final ThreadLocal<Map<String, String>> PREVIOUS_MDC = new ThreadLocal<>();

    @Override
    public ConsumerRecord<K, V> intercept(ConsumerRecord<K, V> record, Consumer<K, V> consumer) {
        PREVIOUS_MDC.set(SagaMdc.snapshot());
        SagaMdc.put(resolveSagaId(record));
        return record;
    }

    @Override
    public void afterRecord(ConsumerRecord<K, V> record, Consumer<K, V> consumer) {
        restoreMdc();
    }

    @Override
    public void clearThreadState(Consumer<?, ?> consumer) {
        restoreMdc();
    }

    @Nullable
    private UUID resolveSagaId(ConsumerRecord<K, V> record) {
        UUID sagaId = fromHeader(record);
        if (sagaId != null) {
            return sagaId;
        }
        sagaId = fromPayload(record.value());
        if (sagaId != null) {
            return sagaId;
        }
        return fromKey(record.key());
    }

    @Nullable
    private UUID fromHeader(ConsumerRecord<K, V> record) {
        var header = record.headers().lastHeader(SagaKafkaHeaders.SAGA_ID);
        if (header == null || header.value() == null) {
            return null;
        }
        try {
            return UUID.fromString(new String(header.value(), StandardCharsets.UTF_8));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Nullable
    private UUID fromPayload(@Nullable Object value) {
        return switch (value) {
            case SagaCommand cmd -> cmd.sagaId();
            case SagaEvent evt -> evt.sagaId();
            case null, default -> null;
        };
    }

    @Nullable
    private UUID fromKey(@Nullable Object key) {
        if (key instanceof String keyString && !keyString.isBlank()) {
            try {
                return UUID.fromString(keyString);
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    private void restoreMdc() {
        Map<String, String> previous = PREVIOUS_MDC.get();
        if (previous != null) {
            SagaMdc.restore(previous);
            PREVIOUS_MDC.remove();
        } else {
            SagaMdc.clear();
        }
    }
}
