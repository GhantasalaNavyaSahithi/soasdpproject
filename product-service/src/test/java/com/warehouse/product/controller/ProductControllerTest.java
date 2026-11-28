package com.warehouse.product.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.warehouse.product.entity.Product;
import com.warehouse.product.exception.BadRequestException;
import com.warehouse.product.exception.ConflictException;
import com.warehouse.product.exception.GlobalExceptionHandler;
import com.warehouse.product.exception.ResourceNotFoundException;
import com.warehouse.product.service.ProductService;

class ProductControllerTest {

    private ProductService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(ProductService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ProductController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static final String BODY =
            "{\"name\":\"Hammer\",\"sku\":\"S1\",\"price\":10,\"stock\":5}";

    @Test
    void getAll_returns200() throws Exception {
        when(service.getAllProducts()).thenReturn(List.of(
                new Product(1L, "Hammer", "S1", "Tools", 10.0, 5, "Active")));

        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Hammer"));
    }

    @Test
    void getById_missing_returns404WithJsonBody() throws Exception {
        when(service.getProductById(9L))
                .thenThrow(new ResourceNotFoundException("Product not found"));

        mvc.perform(get("/api/products/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Product not found"));
    }

    @Test
    void create_returns201() throws Exception {
        when(service.createProduct(any(Product.class))).thenReturn(
                new Product(1L, "Hammer", "S1", "Tools", 10.0, 5, "Active"));

        mvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_invalid_returns400() throws Exception {
        when(service.createProduct(any(Product.class)))
                .thenThrow(new BadRequestException("Product name is required"));

        mvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Product name is required"));
    }

    @Test
    void create_duplicateSku_returns409() throws Exception {
        when(service.createProduct(any(Product.class)))
                .thenThrow(new ConflictException("duplicate"));

        mvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void create_malformedJson_returns400() throws Exception {
        mvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_nonNumericId_returns400() throws Exception {
        mvc.perform(get("/api/products/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void delete_returns204() throws Exception {
        mvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_missing_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("nope"))
                .when(service).deleteProduct(eq(7L));

        mvc.perform(delete("/api/products/7"))
                .andExpect(status().isNotFound());
    }
}
