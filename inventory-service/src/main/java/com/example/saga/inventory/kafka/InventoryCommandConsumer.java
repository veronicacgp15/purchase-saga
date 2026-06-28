package com.example.saga.inventory.kafka;

import com.example.saga.common.KafkaTopics;
import com.example.saga.common.commands.ReleaseInventoryCommand;
import com.example.saga.common.commands.ReserveInventoryCommand;
import com.example.saga.inventory.service.InventoryService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryCommandConsumer {

    private final InventoryService inventoryService;

    public InventoryCommandConsumer(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @KafkaListener(
            topics = KafkaTopics.CMD_INVENTORY_RESERVE,
            groupId = "inventory-service",
            containerFactory = "reserveInventoryKafkaListenerContainerFactory")
    public void handleReserve(ReserveInventoryCommand cmd) {
        inventoryService.reserveInventory(cmd);
    }

    @KafkaListener(
            topics = KafkaTopics.CMD_INVENTORY_RELEASE,
            groupId = "inventory-service",
            containerFactory = "releaseInventoryKafkaListenerContainerFactory")
    public void handleRelease(ReleaseInventoryCommand cmd) {
        inventoryService.releaseInventory(cmd);
    }
}
