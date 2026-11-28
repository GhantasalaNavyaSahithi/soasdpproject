package com.warehouse.inventory.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.warehouse.inventory.entity.Inventory;
import com.warehouse.inventory.exception.BadRequestException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.InventoryRepository;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    public InventoryService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    public List<Inventory> getAllInventory() {
        return inventoryRepository.findAll();
    }

    public Inventory getInventoryById(Long id) {
        return inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found with id: " + id));
    }

    public Inventory createInventory(Inventory inventory) {
        validate(inventory);
        inventory.setId(null);
        return inventoryRepository.save(inventory);
    }

    public Inventory updateInventory(Long id, Inventory inventory) {
        Inventory existing = getInventoryById(id);

        validate(inventory);

        existing.setProductId(inventory.getProductId());
        existing.setWarehouseId(inventory.getWarehouseId());
        existing.setQuantity(inventory.getQuantity());

        return inventoryRepository.save(existing);
    }

    public void deleteInventory(Long id) {
        inventoryRepository.delete(getInventoryById(id));
    }

    /**
     * Decreases stock for a product in a warehouse. Called by order-service
     * when an order reaches a stock-affecting status. All-or-nothing: if the
     * stock is insufficient nothing is changed.
     */
    @Transactional
    public void decreaseStock(Long productId, Long warehouseId,
                              Integer quantity) {

        if (productId == null || warehouseId == null) {
            throw new BadRequestException(
                    "productId and warehouseId are required");
        }
        if (quantity == null || quantity <= 0) {
            throw new BadRequestException("Quantity must be greater than 0");
        }

        List<Inventory> inventories = inventoryRepository
                .findByProductIdAndWarehouseId(productId, warehouseId);

        if (inventories.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No inventory found for product " + productId
                            + " in warehouse " + warehouseId);
        }

        long totalAvailable = inventories.stream()
                .mapToLong(i -> i.getQuantity() == null ? 0 : i.getQuantity())
                .sum();

        if (totalAvailable < quantity) {
            throw new BadRequestException("Insufficient stock: requested "
                    + quantity + " but only " + totalAvailable
                    + " available");
        }

        int remaining = quantity;

        for (Inventory inventory : inventories) {
            if (remaining <= 0) {
                break;
            }
            int available = inventory.getQuantity() == null
                    ? 0 : inventory.getQuantity();
            int decrease = Math.min(available, remaining);

            inventory.setQuantity(available - decrease);
            inventoryRepository.save(inventory);
            remaining -= decrease;
        }
    }

    private void validate(Inventory inventory) {
        if (inventory == null) {
            throw new BadRequestException("Inventory details are required");
        }
        if (inventory.getProductId() == null) {
            throw new BadRequestException("productId is required");
        }
        if (inventory.getWarehouseId() == null) {
            throw new BadRequestException("warehouseId is required");
        }
        if (inventory.getQuantity() == null || inventory.getQuantity() < 0) {
            throw new BadRequestException("Quantity cannot be negative");
        }
    }
}
