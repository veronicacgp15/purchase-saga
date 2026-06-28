package com.example.saga.inventory.kafka;

import com.example.saga.common.KafkaTopics;
import com.example.saga.common.events.SagaEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class InventoryEventProducer {

    private final KafkaTemplate<String, SagaEvent> kafkaTemplate;

    public InventoryEventProducer(KafkaTemplate<String, SagaEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(SagaEvent event) {
        kafkaTemplate.send(KafkaTopics.EVT_INVENTORY, event.sagaId().toString(), event);
    }
}
