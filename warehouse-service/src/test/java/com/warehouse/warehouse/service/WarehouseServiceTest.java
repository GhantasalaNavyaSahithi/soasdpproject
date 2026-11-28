package com.warehouse.warehouse.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.warehouse.warehouse.entity.Warehouse;
import com.warehouse.warehouse.exception.BadRequestException;
import com.warehouse.warehouse.exception.ResourceNotFoundException;
import com.warehouse.warehouse.repository.WarehouseRepository;

class WarehouseServiceTest {

    private WarehouseRepository repository;
    private WarehouseService service;

    @BeforeEach
    void setUp() {
        repository = mock(WarehouseRepository.class);
        service = new WarehouseService(repository);
        when(repository.save(any(Warehouse.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    private Warehouse warehouse(String name, String location,
                                Integer capacity, Integer stock) {
        Warehouse w = new Warehouse();
        w.setName(name);
        w.setLocation(location);
        w.setCapacity(capacity);
        w.setCurrentStock(stock);
        return w;
    }

    @Test
    void create_setsDefaults() {
        Warehouse saved = service.createWarehouse(
                warehouse("Main", "Vijayawada", 1000, null));

        assertEquals(0, saved.getCurrentStock());
        assertEquals("Active", saved.getStatus());
    }

    @Test
    void create_blankName_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createWarehouse(
                warehouse("", "X", 10, 0)));
    }

    @Test
    void create_missingLocation_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createWarehouse(
                warehouse("Main", null, 10, 0)));
    }

    @Test
    void create_negativeCapacity_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createWarehouse(
                warehouse("Main", "X", -1, 0)));
    }

    @Test
    void getById_missing_throwsNotFound() {
        when(repository.findById(3L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.getWarehouseById(3L));
    }

    @Test
    void update_changesFields() {
        Warehouse existing = warehouse("Old", "A", 10, 5);
        existing.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        Warehouse updated = service.updateWarehouse(1L,
                warehouse("New", "B", 50, null));

        assertEquals("New", updated.getName());
        assertEquals(50, updated.getCapacity());
        assertEquals(5, updated.getCurrentStock());
    }

    @Test
    void updateStock_negative_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.updateStock(1L, -4));
    }

    @Test
    void updateStock_null_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.updateStock(1L, null));
    }

    @Test
    void updateStock_missingWarehouse_throwsNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateStock(1L, 4));
    }

    @Test
    void updateStock_valid_saves() {
        Warehouse existing = warehouse("A", "B", 10, 1);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        assertEquals(8, service.updateStock(1L, 8).getCurrentStock());
    }

    @Test
    void delete_missing_throwsNotFound() {
        when(repository.existsById(1L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class,
                () -> service.deleteWarehouse(1L));
    }

    @Test
    void delete_existing_deletes() {
        when(repository.existsById(1L)).thenReturn(true);
        service.deleteWarehouse(1L);
        verify(repository).deleteById(1L);
    }
}
