package com.example.saga.orchestrator.config;

import com.example.saga.common.kafka.SagaKafkaSupport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<String, Object> producerFactory() {
        return SagaKafkaSupport.producerFactory(bootstrapServers);
    }

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate() {
        return SagaKafkaSupport.kafkaTemplate(bootstrapServers);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, com.example.saga.common.events.SagaEvent> kafkaListenerContainerFactory() {
        return SagaKafkaSupport.listenerFactory(SagaKafkaSupport.sagaEventConsumerFactory(bootstrapServers));
    }
}
