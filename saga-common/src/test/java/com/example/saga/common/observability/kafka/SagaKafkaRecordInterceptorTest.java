package com.example.saga.common.observability.kafka;

import com.example.saga.common.commands.CreateOrderCommand;
import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.observability.SagaMdc;
import com.example.saga.common.observability.SagaMdcKeys;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SagaKafkaRecordInterceptorTest {

    private final SagaKafkaRecordInterceptor<String, CreateOrderCommand> interceptor =
            new SagaKafkaRecordInterceptor<>();

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void intercept_putsSagaIdFromHeader_andAfterRecordRestoresPreviousMdc() {
        UUID sagaId = UUID.randomUUID();
        MDC.put("traceId", "existing-trace");

        ConsumerRecord<String, CreateOrderCommand> record = recordWithHeader(sagaId);

        interceptor.intercept(record, null);

        assertThat(MDC.get(SagaMdcKeys.SAGA_ID)).isEqualTo(sagaId.toString());
        assertThat(MDC.get("traceId")).isEqualTo("existing-trace");

        interceptor.afterRecord(record, null);

        assertThat(MDC.get(SagaMdcKeys.SAGA_ID)).isNull();
        assertThat(MDC.get("traceId")).isEqualTo("existing-trace");
    }

    @Test
    void intercept_fallsBackToPayloadSagaId() {
        UUID sagaId = UUID.randomUUID();
        CreateOrderCommand command = new CreateOrderCommand(
                UUID.randomUUID(),
                sagaId,
                UUID.randomUUID(),
                List.of(new OrderItemDto("PROD-001", 1, new BigDecimal("10.00"))));

        ConsumerRecord<String, CreateOrderCommand> record = new ConsumerRecord<>(
                "topic", 0, 0L, sagaId.toString(), command);

        interceptor.intercept(record, null);

        assertThat(SagaMdc.get()).contains(sagaId);
    }

    @Test
    void clearThreadState_cleansMdcWhenAfterRecordWasNotCalled() {
        UUID sagaId = UUID.randomUUID();
        ConsumerRecord<String, CreateOrderCommand> record = recordWithHeader(sagaId);

        interceptor.intercept(record, null);
        assertThat(SagaMdc.get()).contains(sagaId);

        interceptor.clearThreadState(null);

        assertThat(SagaMdc.get()).isEmpty();
    }

    private static ConsumerRecord<String, CreateOrderCommand> recordWithHeader(UUID sagaId) {
        ConsumerRecord<String, CreateOrderCommand> record = new ConsumerRecord<>(
                "topic", 0, 0L, sagaId.toString(), (CreateOrderCommand) null);
        record.headers().add(new RecordHeader(
                SagaKafkaHeaders.SAGA_ID,
                sagaId.toString().getBytes(StandardCharsets.UTF_8)));
        return record;
    }
}
