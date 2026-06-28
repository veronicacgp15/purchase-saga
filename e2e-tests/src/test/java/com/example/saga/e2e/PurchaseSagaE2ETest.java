package com.example.saga.e2e;

import com.example.saga.common.SagaStatus;
import com.example.saga.common.dto.OrderItemDto;
import com.example.saga.common.dto.PurchaseRequest;
import com.example.saga.common.dto.SagaResponse;
import com.example.saga.e2e.config.TestSecurityConfig;
import com.example.saga.e2e.support.SagaE2EInfrastructure;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

@SpringBootTest(
        classes = com.example.saga.orchestrator.SagaOrchestratorApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestSecurityConfig.class)
class PurchaseSagaE2ETest extends SagaE2EInfrastructure {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @Timeout(value = 180, unit = TimeUnit.SECONDS)
    void happyPath_purchaseReachesCompleted() {
        PurchaseRequest request = sampleRequest("OK");

        ResponseEntity<SagaResponse> createResponse = restTemplate.postForEntity(
                "/api/purchases", request, SagaResponse.class);

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(createResponse.getBody()).isNotNull();

        UUID sagaId = createResponse.getBody().sagaId();
        SagaResponse finalState = pollUntilTerminal(sagaId);

        assertThat(finalState.status()).isEqualTo(SagaStatus.COMPLETED);
    }

    @Test
    @Timeout(value = 180, unit = TimeUnit.SECONDS)
    void paymentFailure_purchaseReachesFailed() {
        PurchaseRequest request = sampleRequest("FAIL");

        ResponseEntity<SagaResponse> createResponse = restTemplate.postForEntity(
                "/api/purchases", request, SagaResponse.class);

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(createResponse.getBody()).isNotNull();

        UUID sagaId = createResponse.getBody().sagaId();
        SagaResponse finalState = pollUntilTerminal(sagaId);

        assertThat(finalState.status()).isEqualTo(SagaStatus.FAILED);
    }

    private SagaResponse pollUntilTerminal(UUID sagaId) {
        for (int attempt = 0; attempt < 90; attempt++) {
            ResponseEntity<SagaResponse> response = restTemplate.getForEntity(
                    "/api/purchases/" + sagaId, SagaResponse.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                SagaStatus status = response.getBody().status();
                if (status == SagaStatus.COMPLETED || status == SagaStatus.FAILED) {
                    return response.getBody();
                }
            }

            sleep(1_000);
        }
        fail("Saga %s did not reach a terminal state within 90 seconds", sagaId);
        return null;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while polling saga status", e);
        }
    }

    private static PurchaseRequest sampleRequest(String paymentToken) {
        return new PurchaseRequest(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                List.of(new OrderItemDto("PROD-001", 2, new BigDecimal("29.99"))),
                new BigDecimal("59.98"),
                paymentToken);
    }
}
