package ru.maisonparfums.perfume;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "perfumes")
public class Perfume {

    public enum Gender {MALE, FEMALE, UNISEX}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_key", nullable = false, unique = true)
    private String externalKey;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String brand;

    @Column(name = "\"year\"")
    private Integer year;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Gender gender;

    @Column(name = "family")
    private String family;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "description")
    private String description;

    @Column(name = "shop_price")
    private BigDecimal shopPrice;

    @Column(name = "shop_price_demo", nullable = false)
    private boolean shopPriceDemo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "perfume_notes",
            joinColumns = @JoinColumn(name = "perfume_id"),
            inverseJoinColumns = @JoinColumn(name = "note_id"))
    private Set<Note> notes = new LinkedHashSet<>();

    protected Perfume() {
    }

    public Perfume(String externalKey, String name, String brand, Integer year, Gender gender,
                   String family, String imageUrl, String description) {
        this.externalKey = externalKey;
        this.name = name;
        this.brand = brand;
        this.year = year;
        this.gender = gender;
        this.family = family;
        this.imageUrl = imageUrl;
        this.description = description;
    }

    public Long getId() { return id; }
    public String getExternalKey() { return externalKey; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public Integer getYear() { return year; }
    public Gender getGender() { return gender; }
    public String getFamily() { return family; }
    public String getImageUrl() { return imageUrl; }
    public String getDescription() { return description; }
    public BigDecimal getShopPrice() { return shopPrice; }
    public boolean isShopPriceDemo() { return shopPriceDemo; }
    public void setShopPrice(BigDecimal price) { this.shopPrice = price; this.shopPriceDemo = false; }
    public Instant getCreatedAt() { return createdAt; }
    public Set<Note> getNotes() { return notes; }
}
