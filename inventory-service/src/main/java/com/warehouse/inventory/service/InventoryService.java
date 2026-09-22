package com.warehouse.inventory.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.warehouse.inventory.entity.Inventory;
import com.warehouse.inventory.repository.InventoryRepository;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    public InventoryService(
            InventoryRepository inventoryRepository) {

        this.inventoryRepository = inventoryRepository;
    }

    // ==========================================
    // GET ALL INVENTORY
    // ==========================================

    public List<Inventory> getAllInventory() {

        return inventoryRepository.findAll();
    }

    // ==========================================
    // GET INVENTORY BY ID
    // ==========================================

    public Inventory getInventoryById(Long id) {

        return inventoryRepository.findById(id)
                .orElseThrow(() ->
                    new RuntimeException(
                        "Inventory not found with id: " + id));
    }

    // ==========================================
    // CREATE INVENTORY
    // ==========================================

    public Inventory createInventory(
            Inventory inventory) {

        if (inventory.getQuantity() == null
                || inventory.getQuantity() < 0) {

            throw new RuntimeException(
                    "Quantity cannot be negative");
        }

        return inventoryRepository.save(inventory);
    }

    // ==========================================
    // UPDATE INVENTORY
    // ==========================================

    public Inventory updateInventory(
            Long id,
            Inventory inventory) {

        Inventory existing =
                getInventoryById(id);

        existing.setProductId(
                inventory.getProductId());

        existing.setWarehouseId(
                inventory.getWarehouseId());

        existing.setQuantity(
                inventory.getQuantity());

        return inventoryRepository.save(existing);
    }

    // ==========================================
    // DELETE INVENTORY
    // ==========================================

    public void deleteInventory(Long id) {

        Inventory existing =
                getInventoryById(id);

        inventoryRepository.delete(existing);
    }

    // ==========================================
    // DECREASE STOCK
    // Used when an order is COMPLETED
    // ==========================================

    public void decreaseStock(
            Long productId,
            Long warehouseId,
            Integer quantity) {

        if (quantity == null || quantity <= 0) {

            throw new RuntimeException(
                    "Quantity must be greater than 0");
        }

        List<Inventory> inventories =
                inventoryRepository
                        .findByProductIdAndWarehouseId(
                                productId,
                                warehouseId);

        if (inventories.isEmpty()) {

            throw new RuntimeException(
                    "No inventory found for product "
                    + productId
                    + " in warehouse "
                    + warehouseId);
        }

        int remaining = quantity;

        for (Inventory inventory : inventories) {

            if (remaining <= 0) {
                break;
            }

            int available =
                    inventory.getQuantity();

            int decrease =
                    Math.min(
                            available,
                            remaining);

            inventory.setQuantity(
                    available - decrease);

            inventoryRepository.save(
                    inventory);

            remaining -= decrease;
        }

        if (remaining > 0) {

            throw new RuntimeException(
                    "Insufficient stock");
        }
    }
}