package com.example.saga.common.observability;

import org.slf4j.MDC;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class SagaMdc {

    private SagaMdc() {
    }

    public static void put(UUID sagaId) {
        if (sagaId != null) {
            MDC.put(SagaMdcKeys.SAGA_ID, sagaId.toString());
        }
    }

    public static Optional<UUID> get() {
        String value = MDC.get(SagaMdcKeys.SAGA_ID);
        return value == null ? Optional.empty() : Optional.of(UUID.fromString(value));
    }

    public static void clear() {
        MDC.remove(SagaMdcKeys.SAGA_ID);
    }

    /** Captura el MDC actual para restaurarlo tras procesar un mensaje Kafka. */
    public static Map<String, String> snapshot() {
        return MDC.getCopyOfContextMap();
    }

    /** Restaura un snapshot previo; {@code null} limpia el MDC por completo. */
    public static void restore(Map<String, String> snapshot) {
        if (snapshot != null) {
            MDC.setContextMap(snapshot);
        } else {
            MDC.clear();
        }
    }

    /**
     * Ejecuta código con sagaId y restaura el MDC anterior (importante en Kafka).
     */
    public static void runWith(UUID sagaId, Runnable action) {
        Map<String, String> previous = MDC.getCopyOfContextMap();
        try {
            put(sagaId);
            action.run();
        } finally {
            if (previous != null) {
                MDC.setContextMap(previous);
            } else {
                MDC.clear();
            }
        }
    }

    public static <T> T callWith(UUID sagaId, java.util.concurrent.Callable<T> action) throws Exception {
        Map<String, String> previous = MDC.getCopyOfContextMap();
        try {
            put(sagaId);
            return action.call();
        } finally {
            if (previous != null) {
                MDC.setContextMap(previous);
            } else {
                MDC.clear();
            }
        }
    }
}
