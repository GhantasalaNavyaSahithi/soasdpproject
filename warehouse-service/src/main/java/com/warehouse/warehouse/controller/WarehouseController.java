package com.warehouse.warehouse.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.warehouse.warehouse.entity.Warehouse;
import com.warehouse.warehouse.service.WarehouseService;

@RestController
@RequestMapping("/api/warehouses")
public class WarehouseController {

    private final WarehouseService service;

    public WarehouseController(
            WarehouseService service) {

        this.service = service;
    }

    @GetMapping
    public List<Warehouse> getAllWarehouses() {
        return service.getAllWarehouses();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Warehouse> getWarehouseById(
            @PathVariable Long id) {

        Warehouse warehouse =
                service.getWarehouseById(id);

        if (warehouse == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(warehouse);
    }

    @PostMapping
    public Warehouse createWarehouse(
            @RequestBody Warehouse warehouse) {

        return service.createWarehouse(
                warehouse
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Warehouse> updateWarehouse(
            @PathVariable Long id,
            @RequestBody Warehouse warehouse) {

        Warehouse updated =
                service.updateWarehouse(
                        id,
                        warehouse
                );

        if (updated == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{id}/stock")
    public ResponseEntity<Warehouse> updateStock(
            @PathVariable Long id,
            @RequestBody Warehouse warehouse) {

        Warehouse updated =
                service.updateStock(
                        id,
                        warehouse.getCurrentStock()
                );

        if (updated == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWarehouse(
            @PathVariable Long id) {

        boolean deleted =
                service.deleteWarehouse(id);

        if (!deleted) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }
}