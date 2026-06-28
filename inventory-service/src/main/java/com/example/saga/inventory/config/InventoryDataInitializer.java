package com.example.saga.inventory.config;

import com.example.saga.inventory.domain.Stock;
import com.example.saga.inventory.repository.StockRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InventoryDataInitializer {

    @Bean
    CommandLineRunner seedStock(StockRepository stockRepository) {
        return args -> {
            seedIfMissing(stockRepository, "PROD-001", 100);
            seedIfMissing(stockRepository, "PROD-002", 50);
        };
    }

    private void seedIfMissing(StockRepository stockRepository, String productId, int quantity) {
        if (!stockRepository.existsById(productId)) {
            stockRepository.save(new Stock(productId, quantity));
        }
    }
}
