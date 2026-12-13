package ru.maisonparfums.offer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "offers")
public class Offer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "perfume_id", nullable = false)
    private Long perfumeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Column(name = "volume_ml", nullable = false)
    private int volumeMl;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private String currency;

    @Column(name = "product_url")
    private String productUrl;

    @Column(name = "price_condition")
    private String priceCondition;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OfferSource source = OfferSource.DEMO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OfferStatus status = OfferStatus.ACTIVE;

    @Column(nullable = false)
    private String packaging = "BOTTLE";

    public String getPackaging() { return packaging; }
    void setPackaging(String packaging) { this.packaging = packaging; }

    protected Offer() {
    }

    public Offer(Long perfumeId, Store store, int volumeMl, BigDecimal price, String currency, String productUrl) {
        this.perfumeId = perfumeId;
        this.store = store;
        this.volumeMl = volumeMl;
        this.price = price;
        this.currency = currency;
        this.productUrl = productUrl;
    }

    public void update(BigDecimal price, String currency, String productUrl, OfferSource source, String priceCondition) {
        this.price = price;
        this.currency = currency;
        this.productUrl = productUrl;
        this.priceCondition = priceCondition;
        this.source = source;
        this.status = OfferStatus.ACTIVE;
        this.checkedAt = Instant.now();
    }

    public void markUnavailable() {
        this.source = OfferSource.FEED;
        this.status = OfferStatus.UNAVAILABLE;
        this.checkedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getPerfumeId() { return perfumeId; }
    public Store getStore() { return store; }
    public int getVolumeMl() { return volumeMl; }
    public BigDecimal getPrice() { return price; }
    public String getCurrency() { return currency; }
    public String getProductUrl() { return productUrl; }
    public String getPriceCondition() { return priceCondition; }
    public Instant getCheckedAt() { return checkedAt; }
    public OfferSource getSource() { return source; }
    public OfferStatus getStatus() { return status; }
}
