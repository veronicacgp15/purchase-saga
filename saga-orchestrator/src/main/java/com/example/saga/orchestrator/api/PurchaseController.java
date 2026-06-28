package com.example.saga.orchestrator.api;

import com.example.saga.common.dto.PurchaseRequest;
import com.example.saga.common.dto.SagaResponse;
import com.example.saga.orchestrator.domain.SagaInstance;
import com.example.saga.orchestrator.service.SagaOrchestratorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/purchases")
public class PurchaseController {

    private final SagaOrchestratorService orchestratorService;

    public PurchaseController(SagaOrchestratorService orchestratorService) {
        this.orchestratorService = orchestratorService;
    }

    @PostMapping
    public ResponseEntity<SagaResponse> startPurchase(@RequestBody PurchaseRequest request) {
        SagaInstance saga = orchestratorService.startSaga(request);
        return ResponseEntity.accepted()
                .body(new SagaResponse(saga.getSagaId(), saga.getStatus()));
    }

    @GetMapping("/{sagaId}")
    public ResponseEntity<SagaResponse> getSagaStatus(@PathVariable UUID sagaId) {
        SagaInstance saga = orchestratorService.getSaga(sagaId);
        return ResponseEntity.ok(new SagaResponse(saga.getSagaId(), saga.getStatus()));
    }
}
