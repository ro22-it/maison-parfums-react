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

import java.time.LocalDate;

@Entity
@Table(name = "batches")
public class Batch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_item_id", nullable = false)
    private DeliveryItem deliveryItem;

    @Column(name = "perfume_id", nullable = false)
    private Long perfumeId;

    @Column(name = "quantity_received", nullable = false)
    private int quantityReceived;

    @Column(name = "quantity_available", nullable = false)
    private int quantityAvailable;

    @Column(name = "expires_at", nullable = false)
    private LocalDate expiresAt;

    protected Batch() {
    }

    public Batch(DeliveryItem deliveryItem, Long perfumeId, int quantity, LocalDate expiresAt) {
        this.deliveryItem = deliveryItem;
        this.perfumeId = perfumeId;
        this.quantityReceived = quantity;
        this.quantityAvailable = quantity;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public DeliveryItem getDeliveryItem() { return deliveryItem; }
    public Long getPerfumeId() { return perfumeId; }
    public int getQuantityReceived() { return quantityReceived; }
    public int getQuantityAvailable() { return quantityAvailable; }
    public LocalDate getExpiresAt() { return expiresAt; }

    public void reduceAvailable(int amount) {
        if (amount > quantityAvailable) {
            throw new IllegalStateException("Нельзя списать больше доступного остатка");
        }
        this.quantityAvailable -= amount;
    }

    public void restoreAvailable(int amount) {
        if (amount < 1 || quantityAvailable + amount > quantityReceived) {
            throw new IllegalStateException("Нельзя восстановить больше полученного количества");
        }
        this.quantityAvailable += amount;
    }
}
