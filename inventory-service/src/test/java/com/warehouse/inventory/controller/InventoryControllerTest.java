package com.warehouse.inventory.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.warehouse.inventory.client.LookupClient;
import com.warehouse.inventory.entity.Inventory;
import com.warehouse.inventory.exception.BadRequestException;
import com.warehouse.inventory.exception.GlobalExceptionHandler;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.exception.ServiceUnavailableException;
import com.warehouse.inventory.service.InventoryService;

class InventoryControllerTest {

    private InventoryService service;
    private LookupClient lookup;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(InventoryService.class);
        lookup = mock(LookupClient.class);
        mvc = MockMvcBuilders
                .standaloneSetup(new InventoryController(service, lookup))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAll_returns200() throws Exception {
        when(service.getAllInventory()).thenReturn(
                List.of(new Inventory(1L, 1L, 2L, 5)));

        mvc.perform(get("/api/inventory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quantity").value(5));
    }

    @Test
    void create_returns201() throws Exception {
        when(service.createInventory(any(Inventory.class)))
                .thenReturn(new Inventory(1L, 1L, 2L, 5));

        mvc.perform(post("/api/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"warehouseId\":2,\"quantity\":5}"))
                .andExpect(status().isCreated());
    }

    @Test
    void create_invalid_returns400() throws Exception {
        when(service.createInventory(any(Inventory.class)))
                .thenThrow(new BadRequestException("Quantity cannot be negative"));

        mvc.perform(post("/api/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"warehouseId\":2,\"quantity\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Quantity cannot be negative"));
    }

    @Test
    void decrease_success_returns200() throws Exception {
        mvc.perform(put("/api/inventory/decrease")
                        .param("productId", "1")
                        .param("warehouseId", "2")
                        .param("quantity", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void decrease_insufficientStock_returns400() throws Exception {
        doThrow(new BadRequestException("Insufficient stock"))
                .when(service).decreaseStock(1L, 2L, 99);

        mvc.perform(put("/api/inventory/decrease")
                        .param("productId", "1")
                        .param("warehouseId", "2")
                        .param("quantity", "99"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void decrease_missingParam_returns400() throws Exception {
        mvc.perform(put("/api/inventory/decrease").param("productId", "1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void productDetails_returnsDataFromLookup() throws Exception {
        when(lookup.getProduct(1L)).thenReturn(Map.of("name", "Hammer"));

        mvc.perform(get("/api/inventory/product/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Hammer"));
    }

    @Test
    void productDetails_unknownProduct_returns404() throws Exception {
        when(lookup.getProduct(9L))
                .thenThrow(new ResourceNotFoundException("Product not found"));

        mvc.perform(get("/api/inventory/product/9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void warehouseDetails_serviceDown_returns503() throws Exception {
        when(lookup.getWarehouse(1L))
                .thenThrow(new ServiceUnavailableException("down"));

        mvc.perform(get("/api/inventory/warehouse/1"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void delete_returns204() throws Exception {
        mvc.perform(delete("/api/inventory/1"))
                .andExpect(status().isNoContent());
    }
}
