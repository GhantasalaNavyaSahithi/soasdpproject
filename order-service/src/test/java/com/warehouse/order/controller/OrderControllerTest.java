package com.warehouse.order.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.warehouse.order.entity.Order;
import com.warehouse.order.exception.BadRequestException;
import com.warehouse.order.exception.GlobalExceptionHandler;
import com.warehouse.order.exception.ResourceNotFoundException;
import com.warehouse.order.exception.ServiceUnavailableException;
import com.warehouse.order.service.OrderService;

class OrderControllerTest {

    private OrderService service;
    private MockMvc mvc;

    private static final String BODY =
            "{\"customer\":\"Asha\",\"productId\":1,\"warehouseId\":2,"
            + "\"quantity\":3,\"totalPrice\":50,\"status\":\"Pending\"}";

    @BeforeEach
    void setUp() {
        service = mock(OrderService.class);
        mvc = MockMvcBuilders.standaloneSetup(new OrderController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Order sample() {
        Order o = new Order();
        o.setId(1L);
        o.setCustomer("Asha");
        o.setStatus("Pending");
        return o;
    }

    @Test
    void getAll_returns200() throws Exception {
        when(service.getAllOrders()).thenReturn(List.of(sample()));

        mvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customer").value("Asha"));
    }

    @Test
    void getById_missing_returns404() throws Exception {
        when(service.getOrderById(9L))
                .thenThrow(new ResourceNotFoundException("Order not found"));

        mvc.perform(get("/api/orders/9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_returns201() throws Exception {
        when(service.createOrder(any(Order.class))).thenReturn(sample());

        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_invalid_returns400() throws Exception {
        when(service.createOrder(any(Order.class)))
                .thenThrow(new BadRequestException("Quantity must be greater than 0"));

        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Quantity must be greater than 0"));
    }

    @Test
    void create_inventoryDown_returns503() throws Exception {
        when(service.createOrder(any(Order.class)))
                .thenThrow(new ServiceUnavailableException("down"));

        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void create_unexpectedError_returns500WithJson() throws Exception {
        when(service.createOrder(any(Order.class)))
                .thenThrow(new IllegalStateException("boom"));

        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @Test
    void update_returns200() throws Exception {
        when(service.updateOrder(any(Long.class), any(Order.class)))
                .thenReturn(sample());

        mvc.perform(put("/api/orders/1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    void delete_returns204() throws Exception {
        mvc.perform(delete("/api/orders/1"))
                .andExpect(status().isNoContent());
    }
}
