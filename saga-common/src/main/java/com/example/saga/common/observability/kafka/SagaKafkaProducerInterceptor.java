package com.example.saga.common.observability.kafka;

import com.example.saga.common.commands.SagaCommand;
import com.example.saga.common.events.SagaEvent;
import org.apache.kafka.clients.producer.ProducerInterceptor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.header.Headers;
import java.util.Map;
import java.util.UUID;

public class SagaKafkaProducerInterceptor implements ProducerInterceptor<String, Object> {

    @Override
    public ProducerRecord<String, Object> onSend(ProducerRecord<String, Object> record) {
        UUID sagaId = extractSagaId(record.value());
        if (sagaId != null) {
            Headers headers = record.headers();
            headers.remove(SagaKafkaHeaders.SAGA_ID);
            headers.add(SagaKafkaHeaders.SAGA_ID, sagaId.toString().getBytes());
        }
        return record;
    }

    private UUID extractSagaId(Object value) {
        return switch (value) {
            case SagaCommand cmd -> cmd.sagaId();
            case SagaEvent evt -> evt.sagaId();
            default -> null;
        };
    }

    @Override
    public void onAcknowledgement(RecordMetadata metadata, Exception exception) {
    }

    @Override
    public void close() {
    }

    @Override
    public void configure(Map<String, ?> configs) {
    }
}
