package ru.maisonparfums.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "order_batch_allocations")
public class OrderBatchAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "batch_id", nullable = false)
    private Long batchId;

    @Column(name = "perfume_id", nullable = false)
    private Long perfumeId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "restored_at")
    private Instant restoredAt;

    protected OrderBatchAllocation() {
    }

    public OrderBatchAllocation(Long orderId, Long batchId, Long perfumeId, int quantity) {
        this.orderId = orderId;
        this.batchId = batchId;
        this.perfumeId = perfumeId;
        this.quantity = quantity;
    }

    public Long getOrderId() { return orderId; }
    public Long getBatchId() { return batchId; }
    public Long getPerfumeId() { return perfumeId; }
    public int getQuantity() { return quantity; }
    public Instant getRestoredAt() { return restoredAt; }
    public void markRestored(Instant at) { this.restoredAt = at; }
}
