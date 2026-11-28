package com.warehouse.report.dto;

import java.util.Map;

public record Summary(int products, int warehouses, long totalStockUnits,
                      int orders, Map<String, Long> ordersByStatus, double revenue) {
}
