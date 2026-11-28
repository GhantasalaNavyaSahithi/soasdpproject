package com.warehouse.order.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.warehouse.order.client.InventoryClient;
import com.warehouse.order.entity.Order;
import com.warehouse.order.exception.BadRequestException;
import com.warehouse.order.exception.ResourceNotFoundException;
import com.warehouse.order.repository.OrderRepository;

@Service
public class OrderService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "PENDING", "PROCESSING", "SHIPPED",
            "DELIVERED", "COMPLETED", "CANCELLED");

    // Reaching one of these statuses removes the goods from inventory.
    private static final Set<String> STOCK_AFFECTING =
            Set.of("DELIVERED", "COMPLETED");

    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;

    public OrderService(OrderRepository orderRepository,
                        InventoryClient inventoryClient) {
        this.orderRepository = orderRepository;
        this.inventoryClient = inventoryClient;
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with id: " + id));
    }

    // If the stock update fails the exception rolls the order back too.
    @Transactional
    public Order createOrder(Order order) {
        validate(order);

        if (order.getStatus() == null || order.getStatus().isBlank()) {
            order.setStatus("Pending");
        }
        validateStatus(order.getStatus());

        order.setId(null);
        Order saved = orderRepository.save(order);

        if (affectsStock(saved.getStatus())) {
            inventoryClient.decreaseStock(saved.getProductId(),
                    saved.getWarehouseId(), saved.getQuantity());
        }
        return saved;
    }

    @Transactional
    public Order updateOrder(Long id, Order order) {
        Order existing = getOrderById(id);

        validate(order);

        String newStatus = (order.getStatus() == null
                || order.getStatus().isBlank())
                ? existing.getStatus() : order.getStatus();
        validateStatus(newStatus);

        boolean alreadyDeducted = affectsStock(existing.getStatus());

        existing.setCustomer(order.getCustomer());
        existing.setProductId(order.getProductId());
        existing.setWarehouseId(order.getWarehouseId());
        existing.setQuantity(order.getQuantity());
        existing.setTotalPrice(order.getTotalPrice());
        existing.setStatus(newStatus);

        Order saved = orderRepository.save(existing);

        if (!alreadyDeducted && affectsStock(newStatus)) {
            inventoryClient.decreaseStock(saved.getProductId(),
                    saved.getWarehouseId(), saved.getQuantity());
        }
        return saved;
    }

    public void deleteOrder(Long id) {
        if (!orderRepository.existsById(id)) {
            throw new ResourceNotFoundException(
                    "Order not found with id: " + id);
        }
        orderRepository.deleteById(id);
    }

    // ---------------------------------------------------------

    private boolean affectsStock(String status) {
        return status != null
                && STOCK_AFFECTING.contains(status.trim().toUpperCase(Locale.ROOT));
    }

    private void validateStatus(String status) {
        if (!VALID_STATUSES.contains(status.trim().toUpperCase(Locale.ROOT))) {
            throw new BadRequestException("Invalid order status: " + status);
        }
    }

    private void validate(Order order) {
        if (order == null) {
            throw new BadRequestException("Order details are required");
        }
        if (order.getCustomer() == null || order.getCustomer().isBlank()) {
            throw new BadRequestException("Customer name is required");
        }
        if (order.getProductId() == null) {
            throw new BadRequestException("productId is required");
        }
        if (order.getWarehouseId() == null) {
            throw new BadRequestException("warehouseId is required");
        }
        if (order.getQuantity() == null || order.getQuantity() <= 0) {
            throw new BadRequestException(
                    "Quantity must be greater than 0");
        }
        if (order.getTotalPrice() != null && order.getTotalPrice() < 0) {
            throw new BadRequestException(
                    "Total price cannot be negative");
        }
    }
}
