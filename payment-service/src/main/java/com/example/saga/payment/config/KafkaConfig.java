package com.example.saga.payment.config;

import com.example.saga.common.commands.ProcessPaymentCommand;
import com.example.saga.common.commands.RefundPaymentCommand;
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
    public ConsumerFactory<String, ProcessPaymentCommand> processPaymentConsumerFactory() {
        return SagaKafkaSupport.consumerFactory(bootstrapServers, ProcessPaymentCommand.class);
    }

    @Bean
    public ConsumerFactory<String, RefundPaymentCommand> refundPaymentConsumerFactory() {
        return SagaKafkaSupport.consumerFactory(bootstrapServers, RefundPaymentCommand.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, ProcessPaymentCommand> processPaymentKafkaListenerContainerFactory() {
        return SagaKafkaSupport.listenerFactory(processPaymentConsumerFactory());
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, RefundPaymentCommand> refundPaymentKafkaListenerContainerFactory() {
        return SagaKafkaSupport.listenerFactory(refundPaymentConsumerFactory());
    }
}
