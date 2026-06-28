package com.example.saga.order.config;

import com.example.saga.common.commands.ApproveOrderCommand;
import com.example.saga.common.commands.CancelOrderCommand;
import com.example.saga.common.commands.CreateOrderCommand;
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
    public ConsumerFactory<String, CreateOrderCommand> createOrderConsumerFactory() {
        return SagaKafkaSupport.consumerFactory(bootstrapServers, CreateOrderCommand.class);
    }

    @Bean
    public ConsumerFactory<String, ApproveOrderCommand> approveOrderConsumerFactory() {
        return SagaKafkaSupport.consumerFactory(bootstrapServers, ApproveOrderCommand.class);
    }

    @Bean
    public ConsumerFactory<String, CancelOrderCommand> cancelOrderConsumerFactory() {
        return SagaKafkaSupport.consumerFactory(bootstrapServers, CancelOrderCommand.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, CreateOrderCommand> createOrderKafkaListenerContainerFactory() {
        return SagaKafkaSupport.listenerFactory(createOrderConsumerFactory());
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, ApproveOrderCommand> approveOrderKafkaListenerContainerFactory() {
        return SagaKafkaSupport.listenerFactory(approveOrderConsumerFactory());
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, CancelOrderCommand> cancelOrderKafkaListenerContainerFactory() {
        return SagaKafkaSupport.listenerFactory(cancelOrderConsumerFactory());
    }
}
