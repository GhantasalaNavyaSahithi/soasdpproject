package com.warehouse.warehouse.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.warehouse.warehouse.entity.Warehouse;
import com.warehouse.warehouse.exception.BadRequestException;
import com.warehouse.warehouse.exception.ResourceNotFoundException;
import com.warehouse.warehouse.repository.WarehouseRepository;

@Service
public class WarehouseService {

    private final WarehouseRepository repository;

    public WarehouseService(WarehouseRepository repository) {
        this.repository = repository;
    }

    public List<Warehouse> getAllWarehouses() {
        return repository.findAll();
    }

    public Warehouse getWarehouseById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Warehouse not found with id: " + id));
    }

    public Warehouse createWarehouse(Warehouse warehouse) {
        validate(warehouse);

        warehouse.setId(null);
        warehouse.setName(warehouse.getName().trim());
        warehouse.setLocation(warehouse.getLocation().trim());

        if (warehouse.getCurrentStock() == null) {
            warehouse.setCurrentStock(0);
        }
        if (warehouse.getStatus() == null
                || warehouse.getStatus().isBlank()) {
            warehouse.setStatus("Active");
        }

        return repository.save(warehouse);
    }

    public Warehouse updateWarehouse(Long id, Warehouse warehouse) {
        Warehouse existing = getWarehouseById(id);

        validate(warehouse);

        existing.setName(warehouse.getName().trim());
        existing.setLocation(warehouse.getLocation().trim());
        existing.setCapacity(warehouse.getCapacity());

        if (warehouse.getStatus() != null
                && !warehouse.getStatus().isBlank()) {
            existing.setStatus(warehouse.getStatus());
        }

        return repository.save(existing);
    }

    public Warehouse updateStock(Long id, Integer currentStock) {
        if (currentStock == null) {
            throw new BadRequestException("currentStock is required");
        }
        if (currentStock < 0) {
            throw new BadRequestException("currentStock cannot be negative");
        }

        Warehouse existing = getWarehouseById(id);
        existing.setCurrentStock(currentStock);
        return repository.save(existing);
    }

    public void deleteWarehouse(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException(
                    "Warehouse not found with id: " + id);
        }
        repository.deleteById(id);
    }

    private void validate(Warehouse warehouse) {
        if (warehouse == null) {
            throw new BadRequestException("Warehouse details are required");
        }
        if (warehouse.getName() == null || warehouse.getName().isBlank()) {
            throw new BadRequestException("Warehouse name is required");
        }
        if (warehouse.getLocation() == null
                || warehouse.getLocation().isBlank()) {
            throw new BadRequestException("Warehouse location is required");
        }
        if (warehouse.getCapacity() == null || warehouse.getCapacity() < 0) {
            throw new BadRequestException(
                    "Warehouse capacity must be zero or greater");
        }
        if (warehouse.getCurrentStock() != null
                && warehouse.getCurrentStock() < 0) {
            throw new BadRequestException("currentStock cannot be negative");
        }
    }
}
