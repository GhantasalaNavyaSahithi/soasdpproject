package com.warehouse.inventory.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.warehouse.inventory.entity.Inventory;
import com.warehouse.inventory.exception.BadRequestException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.InventoryRepository;

class InventoryServiceTest {

    private InventoryRepository repository;
    private InventoryService service;

    @BeforeEach
    void setUp() {
        repository = mock(InventoryRepository.class);
        service = new InventoryService(repository);
        when(repository.save(any(Inventory.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void create_valid_saves() {
        Inventory saved = service.createInventory(
                new Inventory(null, 1L, 2L, 10));
        assertEquals(10, saved.getQuantity());
    }

    @Test
    void create_negativeQuantity_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createInventory(
                new Inventory(null, 1L, 2L, -1)));
    }

    @Test
    void create_missingProduct_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createInventory(
                new Inventory(null, null, 2L, 1)));
    }

    @Test
    void create_missingWarehouse_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createInventory(
                new Inventory(null, 1L, null, 1)));
    }

    @Test
    void getById_missing_throwsNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.getInventoryById(1L));
    }

    @Test
    void decreaseStock_reducesQuantity() {
        Inventory inv = new Inventory(1L, 1L, 2L, 10);
        when(repository.findByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(List.of(inv));

        service.decreaseStock(1L, 2L, 4);

        assertEquals(6, inv.getQuantity());
    }

    @Test
    void decreaseStock_spansMultipleRecords() {
        Inventory a = new Inventory(1L, 1L, 2L, 3);
        Inventory b = new Inventory(2L, 1L, 2L, 5);
        when(repository.findByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(List.of(a, b));

        service.decreaseStock(1L, 2L, 6);

        assertEquals(0, a.getQuantity());
        assertEquals(2, b.getQuantity());
    }

    @Test
    void decreaseStock_insufficient_throwsAndChangesNothing() {
        Inventory inv = new Inventory(1L, 1L, 2L, 3);
        when(repository.findByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(List.of(inv));

        assertThrows(BadRequestException.class,
                () -> service.decreaseStock(1L, 2L, 10));

        assertEquals(3, inv.getQuantity());
        verify(repository, never()).save(any());
    }

    @Test
    void decreaseStock_noInventory_throwsNotFound() {
        when(repository.findByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(List.of());

        assertThrows(ResourceNotFoundException.class,
                () -> service.decreaseStock(1L, 2L, 1));
    }

    @Test
    void decreaseStock_zeroQuantity_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.decreaseStock(1L, 2L, 0));
    }

    @Test
    void decreaseStock_nullIds_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.decreaseStock(null, 2L, 1));
    }

    @Test
    void delete_missing_throwsNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.deleteInventory(1L));
    }
}
