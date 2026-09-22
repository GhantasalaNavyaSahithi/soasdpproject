package com.warehouse.warehouse.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.warehouse.warehouse.entity.Warehouse;
import com.warehouse.warehouse.repository.WarehouseRepository;

@Service
public class WarehouseService {

    private final WarehouseRepository repository;

    public WarehouseService(
            WarehouseRepository repository) {

        this.repository = repository;
    }

    public List<Warehouse> getAllWarehouses() {
        return repository.findAll();
    }

    public Warehouse getWarehouseById(Long id) {
        return repository.findById(id)
                .orElse(null);
    }

    public Warehouse createWarehouse(
            Warehouse warehouse) {

        // FIX: ignore any client-supplied id so save() always does an
        // INSERT instead of possibly merging into an existing row.
        warehouse.setId(null);

        if (warehouse.getCurrentStock() == null) {
            warehouse.setCurrentStock(0);
        }

        if (warehouse.getStatus() == null
                || warehouse.getStatus().isBlank()) {
            warehouse.setStatus("Active");
        }

        return repository.save(warehouse);
    }

    public Warehouse updateWarehouse(
            Long id,
            Warehouse warehouse) {

        Warehouse existing =
                repository.findById(id)
                        .orElse(null);

        if (existing == null) {
            return null;
        }

        existing.setName(
                warehouse.getName()
        );

        existing.setLocation(
                warehouse.getLocation()
        );

        existing.setCapacity(
                warehouse.getCapacity()
        );

        if (warehouse.getStatus() != null) {
            existing.setStatus(
                    warehouse.getStatus()
            );
        }

        return repository.save(existing);
    }

    public Warehouse updateStock(
            Long id,
            Integer currentStock) {

        Warehouse existing =
                repository.findById(id)
                        .orElse(null);

        if (existing == null) {
            return null;
        }

        // FIX: guard against a null currentStock in the request body,
        // which previously caused a NullPointerException on unboxing.
        if (currentStock == null) {
            throw new IllegalArgumentException(
                    "currentStock is required and cannot be null");
        }

        existing.setCurrentStock(
                Math.max(currentStock, 0)
        );

        return repository.save(existing);
    }

    public boolean deleteWarehouse(Long id) {

        if (!repository.existsById(id)) {
            return false;
        }

        repository.deleteById(id);

        return true;
    }
}