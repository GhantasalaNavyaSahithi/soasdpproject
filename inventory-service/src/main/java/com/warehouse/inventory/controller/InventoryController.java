package com.warehouse.inventory.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.warehouse.inventory.client.LookupClient;
import com.warehouse.inventory.entity.Inventory;
import com.warehouse.inventory.service.InventoryService;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;
    private final LookupClient lookupClient;

    public InventoryController(InventoryService inventoryService,
                               LookupClient lookupClient) {
        this.inventoryService = inventoryService;
        this.lookupClient = lookupClient;
    }

    @GetMapping
    public List<Inventory> getAllInventory() {
        return inventoryService.getAllInventory();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Inventory> getInventoryById(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.getInventoryById(id));
    }

    // Product details, fetched from product-service via Eureka
    @GetMapping("/product/{productId}")
    public ResponseEntity<Object> getProductDetails(
            @PathVariable Long productId) {
        return ResponseEntity.ok(lookupClient.getProduct(productId));
    }

    // Warehouse details, fetched from warehouse-service via Eureka
    @GetMapping("/warehouse/{warehouseId}")
    public ResponseEntity<Object> getWarehouseDetails(
            @PathVariable Long warehouseId) {
        return ResponseEntity.ok(lookupClient.getWarehouse(warehouseId));
    }

    @PostMapping
    public ResponseEntity<Inventory> createInventory(
            @RequestBody Inventory inventory) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inventoryService.createInventory(inventory));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Inventory> updateInventory(
            @PathVariable Long id,
            @RequestBody Inventory inventory) {
        return ResponseEntity.ok(
                inventoryService.updateInventory(id, inventory));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInventory(@PathVariable Long id) {
        inventoryService.deleteInventory(id);
        return ResponseEntity.noContent().build();
    }

    // Called by order-service
    @PutMapping("/decrease")
    public ResponseEntity<Map<String, String>> decreaseStock(
            @RequestParam Long productId,
            @RequestParam Long warehouseId,
            @RequestParam Integer quantity) {
        inventoryService.decreaseStock(productId, warehouseId, quantity);
        return ResponseEntity.ok(Map.of(
                "message", "Inventory stock decreased successfully"));
    }
}
