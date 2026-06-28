package com.example.saga.order.kafka;

import com.example.saga.common.KafkaTopics;
import com.example.saga.common.events.SagaEvent;
import com.example.saga.common.outbox.OutboxWriter;
import org.springframework.stereotype.Service;

@Service
public class OrderEventProducer {

    private final OutboxWriter outboxWriter;

    public OrderEventProducer(OutboxWriter outboxWriter) {
        this.outboxWriter = outboxWriter;
    }

    public void publish(SagaEvent event) {
        outboxWriter.save(
                "Order",
                event.sagaId(),
                KafkaTopics.EVT_ORDER,
                event.sagaId().toString(),
                event);
    }
}
