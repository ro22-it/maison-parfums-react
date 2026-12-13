package ru.maisonparfums.inventory;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "deliveries")
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(name = "delivery_number", nullable = false, unique = true)
    private String deliveryNumber;

    @Column(name = "delivered_at", nullable = false)
    private LocalDate deliveredAt;

    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeliveryItem> items = new ArrayList<>();

    protected Delivery() {
    }

    public Delivery(Supplier supplier, String deliveryNumber, LocalDate deliveredAt) {
        this.supplier = supplier;
        this.deliveryNumber = deliveryNumber;
        this.deliveredAt = deliveredAt;
    }

    public void addItem(DeliveryItem item) {
        item.setDelivery(this);
        items.add(item);
    }

    public Long getId() { return id; }
    public Supplier getSupplier() { return supplier; }
    public String getDeliveryNumber() { return deliveryNumber; }
    public LocalDate getDeliveredAt() { return deliveredAt; }
    public List<DeliveryItem> getItems() { return items; }
}
