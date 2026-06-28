package com.example.saga.common.outbox;

import com.example.saga.common.kafka.SagaKafkaSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "outbox", name = "enabled", havingValue = "true")
public class OutboxAutoConfiguration {

    @Bean
    KafkaTemplate<String, Object> outboxKafkaTemplate(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        return SagaKafkaSupport.kafkaTemplate(bootstrapServers);
    }

    @Bean
    ObjectMapper outboxObjectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    OutboxTypeRegistry outboxTypeRegistry() {
        return new OutboxTypeRegistry();
    }

    @Bean
    OutboxWriter outboxWriter(
            OutboxMessageRepository repository,
            @Qualifier("outboxObjectMapper") ObjectMapper objectMapper) {
        return new OutboxWriter(repository, objectMapper);
    }

    @Bean
    OutboxPublisher outboxPublisher(
            OutboxMessageRepository repository,
            @Qualifier("outboxKafkaTemplate") KafkaTemplate<String, Object> kafkaTemplate,
            @Qualifier("outboxObjectMapper") ObjectMapper objectMapper,
            OutboxTypeRegistry typeRegistry) {
        return new OutboxPublisher(repository, kafkaTemplate, objectMapper, typeRegistry);
    }
}
