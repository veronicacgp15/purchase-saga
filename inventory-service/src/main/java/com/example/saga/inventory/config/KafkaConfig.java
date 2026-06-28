package com.example.saga.inventory.config;

import com.example.saga.common.commands.ReleaseInventoryCommand;
import com.example.saga.common.commands.ReserveInventoryCommand;
import com.example.saga.common.events.SagaEvent;
import com.example.saga.common.kafka.SagaKafkaSupport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<String, SagaEvent> sagaEventProducerFactory() {
        return SagaKafkaSupport.producerFactory(bootstrapServers);
    }

    @Bean
    public KafkaTemplate<String, SagaEvent> sagaEventKafkaTemplate() {
        return SagaKafkaSupport.kafkaTemplate(bootstrapServers);
    }

    @Bean
    public ConsumerFactory<String, ReserveInventoryCommand> reserveInventoryConsumerFactory() {
        return SagaKafkaSupport.consumerFactory(bootstrapServers, ReserveInventoryCommand.class);
    }

    @Bean
    public ConsumerFactory<String, ReleaseInventoryCommand> releaseInventoryConsumerFactory() {
        return SagaKafkaSupport.consumerFactory(bootstrapServers, ReleaseInventoryCommand.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, ReserveInventoryCommand> reserveInventoryKafkaListenerContainerFactory() {
        return SagaKafkaSupport.listenerFactory(reserveInventoryConsumerFactory());
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, ReleaseInventoryCommand> releaseInventoryKafkaListenerContainerFactory() {
        return SagaKafkaSupport.listenerFactory(releaseInventoryConsumerFactory());
    }
}
