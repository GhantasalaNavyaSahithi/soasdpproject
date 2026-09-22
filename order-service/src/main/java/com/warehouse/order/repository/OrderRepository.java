package com.warehouse.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.warehouse.order.entity.Order;

public interface OrderRepository
        extends JpaRepository<Order, Long> {

}