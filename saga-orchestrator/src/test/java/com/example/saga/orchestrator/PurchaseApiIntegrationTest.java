package com.example.saga.orchestrator;

import com.example.saga.common.KafkaTopics;
import com.example.saga.common.SagaStatus;
import com.example.saga.common.commands.CreateOrderCommand;
import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.dto.PurchaseRequest;
import com.example.saga.common.dto.SagaResponse;
import com.example.saga.orchestrator.config.TestSecurityConfig;
import com.example.saga.orchestrator.support.AbstractIntegrationTest;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestSecurityConfig.class)
class PurchaseApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void startPurchase_returnsAcceptedAndPublishesCreateOrderCommand() {
        PurchaseRequest request = sampleRequest("OK");

        ResponseEntity<SagaResponse> response = restTemplate.postForEntity(
                "/api/purchases", request, SagaResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(SagaStatus.PENDING);

        try (KafkaConsumer<String, CreateOrderCommand> consumer = createOrderCommandConsumer()) {
            consumer.subscribe(List.of(KafkaTopics.CMD_ORDER_CREATE));
            ConsumerRecords<String, CreateOrderCommand> records =
                    consumer.poll(Duration.ofSeconds(15));

            assertThat(records.count()).isGreaterThanOrEqualTo(1);
            ConsumerRecord<String, CreateOrderCommand> record = records.iterator().next();
            CreateOrderCommand command = record.value();

            assertThat(command.sagaId()).isEqualTo(response.getBody().sagaId());
            assertThat(command.items()).hasSize(1);
            assertThat(record.key()).isEqualTo(command.sagaId().toString());
        }
    }

    @Test
    void getSaga_whenNotFound_returns404() {
        UUID missingId = UUID.fromString("00000000-0000-0000-0000-000000000099");

        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/purchases/" + missingId, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("Saga not found");
    }

    private static PurchaseRequest sampleRequest(String paymentToken) {
        return new PurchaseRequest(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                List.of(new OrderItemDto("PROD-001", 2, new BigDecimal("29.99"))),
                new BigDecimal("59.98"),
                paymentToken);
    }

    private KafkaConsumer<String, CreateOrderCommand> createOrderCommandConsumer() {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "purchase-api-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class.getName(),
                JsonDeserializer.TRUSTED_PACKAGES, "com.example.saga.common.*",
                JsonDeserializer.VALUE_DEFAULT_TYPE, CreateOrderCommand.class.getName(),
                JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return new KafkaConsumer<>(props);
    }
}
