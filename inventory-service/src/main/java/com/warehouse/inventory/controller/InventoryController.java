package com.warehouse.inventory.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import com.warehouse.inventory.entity.Inventory;
import com.warehouse.inventory.service.InventoryService;

@RestController
@RequestMapping("/api/inventory")
@CrossOrigin(origins = "*")
public class InventoryController {

    private final InventoryService inventoryService;

    private final RestClient productClient;

    private final RestClient warehouseClient;

    public InventoryController(
            InventoryService inventoryService) {

        this.inventoryService = inventoryService;

        this.productClient = RestClient.builder()
                .baseUrl("http://localhost:8081")
                .build();

        this.warehouseClient = RestClient.builder()
                .baseUrl("http://localhost:8085")
                .build();
    }

    // ==========================================
    // GET ALL
    // ==========================================

    @GetMapping
    public List<Inventory> getAllInventory() {

        return inventoryService.getAllInventory();
    }

    // ==========================================
    // GET BY ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<Inventory> getInventoryById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                inventoryService.getInventoryById(id));
    }

    // ==========================================
    // PRODUCT → INVENTORY COMMUNICATION
    // ==========================================

    @GetMapping("/product/{productId}")
    public ResponseEntity<Object> getProductDetails(
            @PathVariable Long productId) {

        Object product = productClient.get()
                .uri("/api/products/" + productId)
                .retrieve()
                .body(Object.class);

        return ResponseEntity.ok(product);
    }

    // ==========================================
    // WAREHOUSE → INVENTORY COMMUNICATION
    // ==========================================

    @GetMapping("/warehouse/{warehouseId}")
    public ResponseEntity<Object> getWarehouseDetails(
            @PathVariable Long warehouseId) {

        Object warehouse = warehouseClient.get()
                .uri("/api/warehouses/" + warehouseId)
                .retrieve()
                .body(Object.class);

        return ResponseEntity.ok(warehouse);
    }

    // ==========================================
    // CREATE
    // ==========================================

    @PostMapping
    public ResponseEntity<Inventory> createInventory(
            @RequestBody Inventory inventory) {

        return ResponseEntity.ok(
                inventoryService.createInventory(
                        inventory));
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @PutMapping("/{id}")
    public ResponseEntity<Inventory> updateInventory(
            @PathVariable Long id,
            @RequestBody Inventory inventory) {

        return ResponseEntity.ok(
                inventoryService.updateInventory(
                        id,
                        inventory));
    }

    // ==========================================
    // DELETE
    // ==========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteInventory(
            @PathVariable Long id) {

        inventoryService.deleteInventory(id);

        return ResponseEntity.ok(
                "Inventory deleted successfully");
    }

    // ==========================================
    // DECREASE STOCK
    // Called by Order Service
    // ==========================================

    @PutMapping("/decrease")
    public ResponseEntity<String> decreaseStock(
            @RequestParam Long productId,
            @RequestParam Long warehouseId,
            @RequestParam Integer quantity) {

        inventoryService.decreaseStock(
                productId,
                warehouseId,
                quantity);

        return ResponseEntity.ok(
                "Inventory stock decreased successfully");
    }
}