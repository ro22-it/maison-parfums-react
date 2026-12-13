package ru.maisonparfums.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderBatchAllocationRepository extends JpaRepository<OrderBatchAllocation, Long> {
    List<OrderBatchAllocation> findByOrderId(Long orderId);
}
