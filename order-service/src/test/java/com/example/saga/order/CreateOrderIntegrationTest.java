package com.example.saga.order;

import com.example.saga.common.commands.CreateOrderCommand;
import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.order.domain.OrderStatus;
import com.example.saga.order.repository.OrderRepository;
import com.example.saga.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class CreateOrderIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
                    .withDatabaseName("orders");

    @Container
    static KafkaContainer kafka =
            new KafkaContainer(
                    DockerImageName.parse("apache/kafka-native:3.8.0")
                            .asCompatibleSubstituteFor("apache/kafka"));

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("KAFKA_BOOTSTRAP_SERVERS", kafka::getBootstrapServers);
    }

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void createOrder_persistsPendingOrder_andIgnoresDuplicateCommand() {
        UUID sagaId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        CreateOrderCommand command = new CreateOrderCommand(
                eventId,
                sagaId,
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                List.of(new OrderItemDto("PROD-001", 2, new BigDecimal("29.99"))));

        orderService.createOrder(command);
        orderService.createOrder(command);

        assertThat(orderRepository.count()).isOne();
        assertThat(orderRepository.findAll().getFirst().getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(orderRepository.findAll().getFirst().getSagaId()).isEqualTo(sagaId);
    }
}
