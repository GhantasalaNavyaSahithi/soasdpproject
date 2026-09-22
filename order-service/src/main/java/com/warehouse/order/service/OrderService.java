package com.warehouse.order.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.warehouse.order.entity.Order;
import com.warehouse.order.repository.OrderRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final RestClient restClient;

    public OrderService(
            OrderRepository orderRepository) {

        this.orderRepository = orderRepository;

        this.restClient = RestClient.builder()
                .baseUrl("http://localhost:8082")
                .build();
    }

    // ==========================================
    // GET ALL ORDERS
    // ==========================================

    public List<Order> getAllOrders() {

        return orderRepository.findAll();
    }

    // ==========================================
    // GET ORDER BY ID
    // ==========================================

    public Order getOrderById(Long id) {

        return orderRepository.findById(id)
                .orElseThrow(
                        () -> new RuntimeException(
                                "Order not found"
                        )
                );
    }

    // ==========================================
    // CREATE ORDER
    // ==========================================

    public Order createOrder(Order order) {

        if (order.getStatus() == null
                || order.getStatus().isBlank()) {

            order.setStatus("Pending");
        }

        if (order.getQuantity() == null
                || order.getQuantity() <= 0) {

            throw new IllegalArgumentException(
                    "Quantity must be greater than 0"
            );
        }

        Order savedOrder =
                orderRepository.save(order);

        // If an order is created directly as COMPLETED,
        // decrease inventory immediately.
        if ("COMPLETED".equalsIgnoreCase(
                savedOrder.getStatus())) {

            decreaseInventory(savedOrder);
        }

        return savedOrder;
    }

    // ==========================================
    // UPDATE ORDER
    // ==========================================

    public Order updateOrder(
            Long id,
            Order order) {

        Order existing =
                getOrderById(id);

        String oldStatus =
                existing.getStatus();

        existing.setCustomer(
                order.getCustomer());

        existing.setProductId(
                order.getProductId());

        existing.setWarehouseId(
                order.getWarehouseId());

        existing.setQuantity(
                order.getQuantity());

        existing.setTotalPrice(
                order.getTotalPrice());

        existing.setStatus(
                order.getStatus());

        Order updatedOrder =
                orderRepository.save(existing);

        // Decrease inventory ONLY when the order
        // changes from non-completed to COMPLETED.
        if (!"COMPLETED".equalsIgnoreCase(oldStatus)
                && "COMPLETED".equalsIgnoreCase(
                        updatedOrder.getStatus())) {

            decreaseInventory(updatedOrder);
        }

        return updatedOrder;
    }

    // ==========================================
    // DELETE ORDER
    // ==========================================

    public void deleteOrder(Long id) {

        orderRepository.deleteById(id);
    }

    // ==========================================
    // ORDER → INVENTORY COMMUNICATION
    // ==========================================

    private void decreaseInventory(Order order) {

        restClient.put()
                .uri(uriBuilder ->
                        uriBuilder
                                .path(
                                    "/api/inventory/decrease")
                                .queryParam(
                                    "productId",
                                    order.getProductId())
                                .queryParam(
                                    "warehouseId",
                                    order.getWarehouseId())
                                .queryParam(
                                    "quantity",
                                    order.getQuantity())
                                .build())
                .retrieve()
                .toBodilessEntity();
    }
}