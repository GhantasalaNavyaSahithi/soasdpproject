package com.warehouse.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.warehouse.report.client.ServiceClient;
import com.warehouse.report.dto.LowStockItem;
import com.warehouse.report.dto.Summary;
import com.warehouse.report.dto.WarehouseStock;
import com.warehouse.report.exception.BadRequestException;
import com.warehouse.report.exception.ServiceUnavailableException;

class ReportServiceTest {

    private ServiceClient client;
    private ReportService service;

    @BeforeEach
    void setUp() {
        client = mock(ServiceClient.class);
        service = new ReportService(client, 10);

        when(client.getList("product-service", "/api/products")).thenReturn(List.of(
                Map.of("id", 1, "name", "Bolt", "sku", "B1"),
                Map.of("id", 2, "name", "Nut", "sku", "N1")));
        when(client.getList("warehouse-service", "/api/warehouses")).thenReturn(List.of(
                Map.of("id", 7, "name", "Main", "capacity", 200)));
        when(client.getList("inventory-service", "/api/inventory")).thenReturn(List.of(
                Map.of("productId", 1, "warehouseId", 7, "quantity", 30),
                Map.of("productId", 1, "warehouseId", 7, "quantity", 20)));
        when(client.getList("order-service", "/api/orders")).thenReturn(List.of(
                Map.of("status", "Delivered", "totalPrice", 100.0),
                Map.of("status", "Pending", "totalPrice", 40.0)));
    }

    @Test
    void summary_countsRevenueOnlyForFulfilledOrders() {
        Summary summary = service.summary();

        assertThat(summary.products()).isEqualTo(2);
        assertThat(summary.totalStockUnits()).isEqualTo(50);
        assertThat(summary.revenue()).isEqualTo(100.0);
        assertThat(summary.ordersByStatus()).containsEntry("PENDING", 1L).containsEntry("DELIVERED", 1L);
    }

    @Test
    void lowStock_includesProductsWithoutAnyInventory() {
        assertThat(service.lowStock(null))
                .extracting(LowStockItem::sku)
                .containsExactly("N1");
    }

    @Test
    void lowStock_negativeThreshold_isRejected() {
        assertThatThrownBy(() -> service.lowStock(-1)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void warehouseStock_calculatesUtilisation() {
        assertThat(service.warehouseStock())
                .singleElement()
                .extracting(WarehouseStock::units, WarehouseStock::utilisationPercent)
                .containsExactly(50L, 25.0);
    }

    @Test
    void dependencyDown_propagates() {
        when(client.getList("order-service", "/api/orders"))
                .thenThrow(new ServiceUnavailableException("down"));

        assertThatThrownBy(() -> service.summary()).isInstanceOf(ServiceUnavailableException.class);
    }
}
