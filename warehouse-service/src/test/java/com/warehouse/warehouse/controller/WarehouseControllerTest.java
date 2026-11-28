package com.warehouse.warehouse.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.warehouse.warehouse.entity.Warehouse;
import com.warehouse.warehouse.exception.BadRequestException;
import com.warehouse.warehouse.exception.GlobalExceptionHandler;
import com.warehouse.warehouse.exception.ResourceNotFoundException;
import com.warehouse.warehouse.service.WarehouseService;

class WarehouseControllerTest {

    private WarehouseService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(WarehouseService.class);
        mvc = MockMvcBuilders
                .standaloneSetup(new WarehouseController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static final String BODY =
            "{\"name\":\"Main\",\"location\":\"X\",\"capacity\":100}";

    @Test
    void getById_returns200() throws Exception {
        Warehouse w = new Warehouse();
        w.setId(1L);
        w.setName("Main");
        when(service.getWarehouseById(1L)).thenReturn(w);

        mvc.perform(get("/api/warehouses/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Main"));
    }

    @Test
    void getById_missing_returns404() throws Exception {
        when(service.getWarehouseById(2L))
                .thenThrow(new ResourceNotFoundException("missing"));

        mvc.perform(get("/api/warehouses/2"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("missing"));
    }

    @Test
    void create_returns201() throws Exception {
        Warehouse w = new Warehouse();
        w.setId(1L);
        when(service.createWarehouse(any(Warehouse.class))).thenReturn(w);

        mvc.perform(post("/api/warehouses")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void create_invalid_returns400() throws Exception {
        when(service.createWarehouse(any(Warehouse.class)))
                .thenThrow(new BadRequestException("bad"));

        mvc.perform(post("/api/warehouses")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest());
    }

    @Test
    void delete_returns204() throws Exception {
        mvc.perform(delete("/api/warehouses/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void wrongMethod_returns405NotServerError() throws Exception {
        mvc.perform(post("/api/warehouses/1"))
                .andExpect(status().isMethodNotAllowed());
    }
}
