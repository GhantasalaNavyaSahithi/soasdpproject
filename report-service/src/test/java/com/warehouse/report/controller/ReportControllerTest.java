package com.warehouse.report.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.warehouse.report.dto.LowStockItem;
import com.warehouse.report.exception.GlobalExceptionHandler;
import com.warehouse.report.exception.ServiceUnavailableException;
import com.warehouse.report.service.ReportService;

class ReportControllerTest {

    private ReportService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(ReportService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ReportController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void lowStock_returns200() throws Exception {
        when(service.lowStock(5)).thenReturn(List.of(new LowStockItem(1, "Bolt", "B1", 2)));

        mvc.perform(get("/api/reports/low-stock?threshold=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("B1"));
    }

    @Test
    void lowStock_nonNumericThreshold_returns400() throws Exception {
        mvc.perform(get("/api/reports/low-stock?threshold=abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void summary_dependencyDown_returns503() throws Exception {
        when(service.summary()).thenThrow(new ServiceUnavailableException("down"));

        mvc.perform(get("/api/reports/summary"))
                .andExpect(status().isServiceUnavailable());
    }
}
