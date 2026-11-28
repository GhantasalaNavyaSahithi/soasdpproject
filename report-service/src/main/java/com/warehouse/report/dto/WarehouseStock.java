package com.warehouse.report.dto;

public record WarehouseStock(long warehouseId, String name, long units,
                             long capacity, double utilisationPercent) {
}
