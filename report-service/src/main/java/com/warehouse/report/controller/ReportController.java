package com.warehouse.report.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.warehouse.report.dto.LowStockItem;
import com.warehouse.report.dto.Summary;
import com.warehouse.report.dto.WarehouseStock;
import com.warehouse.report.service.ReportService;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public Summary summary() {
        return service.summary();
    }

    @GetMapping("/low-stock")
    public List<LowStockItem> lowStock(
            @RequestParam(name = "threshold", required = false) Integer threshold) {
        return service.lowStock(threshold);
    }

    @GetMapping("/warehouse-stock")
    public List<WarehouseStock> warehouseStock() {
        return service.warehouseStock();
    }
}
