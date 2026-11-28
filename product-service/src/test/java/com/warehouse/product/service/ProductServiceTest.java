package com.warehouse.product.service;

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

import com.warehouse.product.entity.Product;
import com.warehouse.product.exception.BadRequestException;
import com.warehouse.product.exception.ConflictException;
import com.warehouse.product.exception.ResourceNotFoundException;
import com.warehouse.product.repository.ProductRepository;

class ProductServiceTest {

    private ProductRepository repository;
    private ProductService service;

    @BeforeEach
    void setUp() {
        repository = mock(ProductRepository.class);
        service = new ProductService(repository);
        when(repository.save(any(Product.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    private Product product(String name, String sku, Double price,
                            Integer stock) {
        return new Product(null, name, sku, "Tools", price, stock, null);
    }

    @Test
    void createProduct_appliesDefaultsAndSaves() {
        when(repository.findBySku("SKU-1")).thenReturn(Optional.empty());

        Product saved = service.createProduct(
                product("  Hammer ", "SKU-1", 10.0, null));

        assertEquals("Hammer", saved.getName());
        assertEquals(0, saved.getStock());
        assertEquals("Active", saved.getStatus());
    }

    @Test
    void createProduct_blankName_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createProduct(
                product(" ", "SKU-1", 10.0, 1)));
        verify(repository, never()).save(any());
    }

    @Test
    void createProduct_missingSku_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createProduct(
                product("Hammer", null, 10.0, 1)));
    }

    @Test
    void createProduct_negativePrice_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createProduct(
                product("Hammer", "SKU-1", -1.0, 1)));
    }

    @Test
    void createProduct_negativeStock_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createProduct(
                product("Hammer", "SKU-1", 1.0, -5)));
    }

    @Test
    void createProduct_duplicateSku_throwsConflict() {
        when(repository.findBySku("SKU-1")).thenReturn(Optional.of(
                new Product(9L, "Other", "SKU-1", "x", 1.0, 1, "Active")));

        assertThrows(ConflictException.class, () -> service.createProduct(
                product("Hammer", "SKU-1", 10.0, 1)));
    }

    @Test
    void getProductById_missing_throwsNotFound() {
        when(repository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.getProductById(5L));
    }

    @Test
    void updateProduct_updatesFields() {
        Product existing = new Product(1L, "Old", "SKU-1", "a", 1.0, 1, "Active");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.findBySku("SKU-1")).thenReturn(Optional.of(existing));

        Product updated = service.updateProduct(1L,
                product("New", "SKU-1", 5.0, 7));

        assertEquals("New", updated.getName());
        assertEquals(7, updated.getStock());
    }

    @Test
    void updateProduct_skuUsedByAnotherProduct_throwsConflict() {
        Product existing = new Product(1L, "Old", "SKU-1", "a", 1.0, 1, "Active");
        Product other = new Product(2L, "Other", "SKU-2", "a", 1.0, 1, "Active");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.findBySku("SKU-2")).thenReturn(Optional.of(other));

        assertThrows(ConflictException.class, () -> service.updateProduct(1L,
                product("New", "SKU-2", 5.0, 7)));
    }

    @Test
    void updateProduct_missing_throwsNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateProduct(1L, product("A", "B", 1.0, 1)));
    }

    @Test
    void deleteProduct_missing_throwsNotFound() {
        when(repository.existsById(1L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class,
                () -> service.deleteProduct(1L));
    }

    @Test
    void deleteProduct_existing_deletes() {
        when(repository.existsById(1L)).thenReturn(true);
        service.deleteProduct(1L);
        verify(repository).deleteById(1L);
    }

    @Test
    void getAllProducts_returnsList() {
        when(repository.findAll()).thenReturn(List.of(
                new Product(1L, "A", "S", "c", 1.0, 1, "Active")));
        assertEquals(1, service.getAllProducts().size());
    }
}
