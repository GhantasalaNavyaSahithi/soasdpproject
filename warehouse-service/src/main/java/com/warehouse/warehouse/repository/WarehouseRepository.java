package com.warehouse.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.warehouse.warehouse.entity.Warehouse;

public interface WarehouseRepository
        extends JpaRepository<Warehouse, Long> {
}