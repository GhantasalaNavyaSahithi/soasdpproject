package com.warehouse.report.dto;

public record LowStockItem(long productId, String name, String sku, long available) {
}
