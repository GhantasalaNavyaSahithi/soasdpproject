package com.warehouse.report.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.warehouse.report.client.ServiceClient;
import com.warehouse.report.dto.LowStockItem;
import com.warehouse.report.dto.Summary;
import com.warehouse.report.dto.WarehouseStock;
import com.warehouse.report.exception.BadRequestException;

@Service
public class ReportService {

    private final ServiceClient client;
    private final int defaultThreshold;

    public ReportService(ServiceClient client,
            @Value("${report.low-stock-threshold:10}") int defaultThreshold) {
        this.client = client;
        this.defaultThreshold = defaultThreshold;
    }

    public Summary summary() {
        List<Map<String, Object>> orders = orders();

        Map<String, Long> byStatus = new TreeMap<>();
        double revenue = 0;
        for (Map<String, Object> order : orders) {
            String status = String.valueOf(order.get("status")).toUpperCase(Locale.ROOT);
            byStatus.merge(status, 1L, Long::sum);
            if (status.equals("DELIVERED") || status.equals("COMPLETED")) {
                revenue += order.get("totalPrice") instanceof Number n ? n.doubleValue() : 0;
            }
        }
        long units = inventory().stream().mapToLong(i -> number(i, "quantity")).sum();

        return new Summary(products().size(), warehouses().size(), units,
                orders.size(), byStatus, revenue);
    }

    /** Products whose total stock across all warehouses is below the threshold. */
    public List<LowStockItem> lowStock(Integer threshold) {
        int limit = threshold == null ? defaultThreshold : threshold;
        if (limit < 0) {
            throw new BadRequestException("threshold cannot be negative");
        }
        Map<Long, Long> stock = inventory().stream().collect(Collectors.groupingBy(
                i -> number(i, "productId"),
                Collectors.summingLong(i -> number(i, "quantity"))));

        return products().stream()
                .map(p -> new LowStockItem(number(p, "id"),
                        String.valueOf(p.get("name")),
                        String.valueOf(p.get("sku")),
                        stock.getOrDefault(number(p, "id"), 0L)))
                .filter(item -> item.available() < limit)
                .sorted(Comparator.comparingLong(LowStockItem::available))
                .toList();
    }

    public List<WarehouseStock> warehouseStock() {
        Map<Long, Long> units = inventory().stream().collect(Collectors.groupingBy(
                i -> number(i, "warehouseId"),
                Collectors.summingLong(i -> number(i, "quantity"))));

        return warehouses().stream()
                .map(w -> {
                    long id = number(w, "id");
                    long used = units.getOrDefault(id, 0L);
                    long capacity = number(w, "capacity");
                    double percent = capacity == 0 ? 0 : Math.round(used * 1000.0 / capacity) / 10.0;
                    return new WarehouseStock(id, String.valueOf(w.get("name")),
                            used, capacity, percent);
                })
                .toList();
    }

    private List<Map<String, Object>> products() {
        return client.getList("product-service", "/api/products");
    }

    private List<Map<String, Object>> warehouses() {
        return client.getList("warehouse-service", "/api/warehouses");
    }

    private List<Map<String, Object>> inventory() {
        return client.getList("inventory-service", "/api/inventory");
    }

    private List<Map<String, Object>> orders() {
        return client.getList("order-service", "/api/orders");
    }

    private static long number(Map<String, Object> row, String field) {
        return row.get(field) instanceof Number n ? n.longValue() : 0L;
    }
}
