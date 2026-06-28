package com.example.saga.common.observability.config;

import io.micrometer.context.ContextRegistry;
import io.micrometer.context.ThreadLocalAccessor;
import jakarta.annotation.PostConstruct;
import org.slf4j.MDC;
import org.springframework.context.annotation.Configuration;
import java.util.Map;

@Configuration
public class SagaMdcContextPropagationConfig {
    @PostConstruct
    void registerMdcAccessor() {
        ContextRegistry.getInstance().registerThreadLocalAccessor(new ThreadLocalAccessor<Map<String, String>>() {
            @Override
            public Object key() {
                return "mdc";
            }

            @Override
            public Map<String, String> getValue() {
                return MDC.getCopyOfContextMap();
            }

            @Override
            public void setValue(Map<String, String> value) {
                if (value == null) {
                    MDC.clear();
                } else {
                    MDC.setContextMap(value);
                }
            }

            @Override
            public void reset() {
                MDC.clear();
            }
        });
    }
}
