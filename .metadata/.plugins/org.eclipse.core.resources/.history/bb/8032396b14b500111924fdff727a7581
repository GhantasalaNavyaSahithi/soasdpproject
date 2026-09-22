package com.warehouse.inventory.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.warehouse.inventory.entity.Inventory;

public interface InventoryRepository
        extends JpaRepository<Inventory, Long> {

    List<Inventory> findByProductIdAndWarehouseId(
            Long productId,
            Long warehouseId);
}