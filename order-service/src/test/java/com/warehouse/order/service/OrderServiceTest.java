package com.warehouse.order.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.warehouse.order.client.InventoryClient;
import com.warehouse.order.entity.Order;
import com.warehouse.order.exception.BadRequestException;
import com.warehouse.order.exception.ResourceNotFoundException;
import com.warehouse.order.exception.ServiceUnavailableException;
import com.warehouse.order.repository.OrderRepository;

class OrderServiceTest {

    private OrderRepository repository;
    private InventoryClient inventoryClient;
    private OrderService service;

    @BeforeEach
    void setUp() {
        repository = mock(OrderRepository.class);
        inventoryClient = mock(InventoryClient.class);
        service = new OrderService(repository, inventoryClient);
        when(repository.save(any(Order.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    private Order order(String status) {
        Order o = new Order();
        o.setCustomer("Asha");
        o.setProductId(1L);
        o.setWarehouseId(2L);
        o.setQuantity(4);
        o.setTotalPrice(100.0);
        o.setStatus(status);
        return o;
    }

    @Test
    void create_defaultsStatusToPending_andDoesNotTouchStock() {
        Order saved = service.createOrder(order(null));

        assertEquals("Pending", saved.getStatus());
        verify(inventoryClient, never()).decreaseStock(any(), any(), any());
    }

    @Test
    void create_completedOrder_decreasesStock() {
        service.createOrder(order("Completed"));
        verify(inventoryClient).decreaseStock(1L, 2L, 4);
    }

    @Test
    void create_stockUpdateFails_exceptionPropagates() {
        doThrow(new BadRequestException("Insufficient stock"))
                .when(inventoryClient).decreaseStock(any(), any(), any());

        assertThrows(BadRequestException.class,
                () -> service.createOrder(order("Delivered")));
    }

    @Test
    void create_inventoryServiceDown_throwsServiceUnavailable() {
        doThrow(new ServiceUnavailableException("down"))
                .when(inventoryClient).decreaseStock(any(), any(), any());

        assertThrows(ServiceUnavailableException.class,
                () -> service.createOrder(order("Completed")));
    }

    @Test
    void create_blankCustomer_throwsBadRequest() {
        Order o = order("Pending");
        o.setCustomer(" ");
        assertThrows(BadRequestException.class, () -> service.createOrder(o));
        verify(repository, never()).save(any());
    }

    @Test
    void create_zeroQuantity_throwsBadRequest() {
        Order o = order("Pending");
        o.setQuantity(0);
        assertThrows(BadRequestException.class, () -> service.createOrder(o));
    }

    @Test
    void create_missingProduct_throwsBadRequest() {
        Order o = order("Pending");
        o.setProductId(null);
        assertThrows(BadRequestException.class, () -> service.createOrder(o));
    }

    @Test
    void create_negativePrice_throwsBadRequest() {
        Order o = order("Pending");
        o.setTotalPrice(-1.0);
        assertThrows(BadRequestException.class, () -> service.createOrder(o));
    }

    @Test
    void create_invalidStatus_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.createOrder(order("Teleported")));
    }

    @Test
    void update_toDelivered_decreasesStockOnce() {
        Order existing = order("Shipped");
        existing.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        service.updateOrder(1L, order("Delivered"));

        verify(inventoryClient, times(1)).decreaseStock(1L, 2L, 4);
    }

    @Test
    void update_alreadyDelivered_doesNotDecreaseAgain() {
        Order existing = order("Delivered");
        existing.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        service.updateOrder(1L, order("Completed"));

        verify(inventoryClient, never()).decreaseStock(any(), any(), any());
    }

    @Test
    void update_toCancelled_doesNotTouchStock() {
        Order existing = order("Pending");
        existing.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        Order updated = service.updateOrder(1L, order("Cancelled"));

        assertEquals("Cancelled", updated.getStatus());
        verify(inventoryClient, never()).decreaseStock(any(), any(), any());
    }

    @Test
    void update_missing_throwsNotFound() {
        when(repository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateOrder(5L, order("Pending")));
    }

    @Test
    void getById_missing_throwsNotFound() {
        when(repository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.getOrderById(5L));
    }

    @Test
    void delete_missing_throwsNotFound() {
        when(repository.existsById(5L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class,
                () -> service.deleteOrder(5L));
    }

    @Test
    void delete_existing_deletes() {
        when(repository.existsById(5L)).thenReturn(true);
        service.deleteOrder(5L);
        verify(repository).deleteById(5L);
    }
}
