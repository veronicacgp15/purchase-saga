package com.example.saga.e2e.support;

import com.example.saga.inventory.InventoryServiceApplication;
import com.example.saga.order.OrderServiceApplication;
import com.example.saga.payment.PaymentServiceApplication;
import org.junit.jupiter.api.AfterAll;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;

public abstract class SagaE2EInfrastructure {

    protected static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
                    .withDatabaseName("postgres")
                    .withUsername("test")
                    .withPassword("test")
                    .withInitScript("e2e/init-databases.sql");

    protected static final KafkaContainer kafka =
            new KafkaContainer(
                    DockerImageName.parse("apache/kafka-native:3.8.0")
                            .asCompatibleSubstituteFor("apache/kafka"))
                    .withStartupTimeout(Duration.ofMinutes(5));

    protected static ConfigurableApplicationContext orderApp;
    protected static ConfigurableApplicationContext inventoryApp;
    protected static ConfigurableApplicationContext paymentApp;

    static {
        postgres.start();
        kafka.start();
        orderApp = startWorker(OrderServiceApplication.class, "orders");
        inventoryApp = startWorker(InventoryServiceApplication.class, "inventory");
        paymentApp = startWorker(PaymentServiceApplication.class, "payments");
        waitForWorkers();
    }

    @DynamicPropertySource
    static void orchestratorProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> jdbcUrl("orchestrator"));
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("KAFKA_BOOTSTRAP_SERVERS", kafka::getBootstrapServers);
        registry.add("POSTGRES_HOST", postgres::getHost);
        registry.add("POSTGRES_PORT", () -> postgres.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT));
    }

    @AfterAll
    static void shutdownWorkers() {
        closeQuietly(paymentApp);
        closeQuietly(inventoryApp);
        closeQuietly(orderApp);
    }

    private static ConfigurableApplicationContext startWorker(Class<?> applicationClass, String database) {
        String serviceName = applicationClass.getSimpleName().replace("Application", "").toLowerCase();
        String bootstrapServers = kafka.getBootstrapServers();
        String datasourceUrl = jdbcUrl(database);
        // Command-line args override OS env vars (e.g. KAFKA_BOOTSTRAP_SERVERS=localhost:9092 from Docker).
        return new SpringApplicationBuilder(applicationClass)
                .web(WebApplicationType.NONE)
                .profiles("test")
                .properties(
                        "spring.application.name=" + serviceName,
                        "saga.payment.fail-token=FAIL",
                        "logging.level.com.example.saga=INFO")
                .run(
                        "--KAFKA_BOOTSTRAP_SERVERS=" + bootstrapServers,
                        "--spring.kafka.bootstrap-servers=" + bootstrapServers,
                        "--spring.kafka.consumer.auto-offset-reset=earliest",
                        "--spring.datasource.url=" + datasourceUrl,
                        "--spring.datasource.username=" + postgres.getUsername(),
                        "--spring.datasource.password=" + postgres.getPassword());
    }

    private static String jdbcUrl(String database) {
        return "jdbc:postgresql://%s:%d/%s".formatted(
                postgres.getHost(),
                postgres.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT),
                database);
    }

    private static void waitForWorkers() {
        try {
            Thread.sleep(10_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for worker services", e);
        }
    }

    private static void closeQuietly(ConfigurableApplicationContext context) {
        if (context != null) {
            context.close();
        }
    }
}
