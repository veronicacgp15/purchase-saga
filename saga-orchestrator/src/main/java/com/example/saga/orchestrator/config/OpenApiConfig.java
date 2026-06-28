package com.example.saga.orchestrator.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI purchaseSagaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Purchase Saga API")
                        .description("""
                                API del orquestador Saga para iniciar compras distribuidas \
                                y consultar su estado. Los microservicios participantes se coordinan \
                                vía Apache Kafka.""")
                        .version("1.0.0")
                        .contact(new Contact().name("Purchase Saga Demo")));
    }
}
