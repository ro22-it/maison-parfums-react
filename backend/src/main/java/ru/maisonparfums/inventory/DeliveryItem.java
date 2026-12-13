package ru.maisonparfums.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "delivery_items")
public class DeliveryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_id", nullable = false)
    private Delivery delivery;

    @Column(name = "perfume_id", nullable = false)
    private Long perfumeId;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_cost", nullable = false)
    private BigDecimal unitCost;

    protected DeliveryItem() {
    }

    public DeliveryItem(Long perfumeId, int quantity, BigDecimal unitCost) {
        this.perfumeId = perfumeId;
        this.quantity = quantity;
        this.unitCost = unitCost;
    }

    void setDelivery(Delivery delivery) {
        this.delivery = delivery;
    }

    public Long getId() { return id; }
    public Delivery getDelivery() { return delivery; }
    public Long getPerfumeId() { return perfumeId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitCost() { return unitCost; }
}
