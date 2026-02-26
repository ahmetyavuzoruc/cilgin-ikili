package org.cilginIkili.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "product_snapshots",
        indexes = {
                @Index(name = "idx_product_ean", columnList = "ean"),
                @Index(name = "idx_product_category", columnList = "categoryCode"),
                @Index(name = "idx_product_seen", columnList = "seenAt")
        })
public class ProductSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String categoryCode;

    @Column(nullable = false)
    private String ean; // veya bol product id varsa onu da tutarsın

    @Column(nullable = false)
    private String title;

    private String brand;

    private BigDecimal price;

    private Double rating;

    private Integer reviewCount;

    @Column(nullable = false)
    private Instant seenAt = Instant.now();

    protected ProductSnapshot() {}

    public ProductSnapshot(
            String categoryCode, String ean, String title, String brand,
            BigDecimal price, Double rating, Integer reviewCount
    ) {
        this.categoryCode = categoryCode;
        this.ean = ean;
        this.title = title;
        this.brand = brand;
        this.price = price;
        this.rating = rating;
        this.reviewCount = reviewCount;
    }

    public Long getId() { return id; }
    public String getCategoryCode() { return categoryCode; }
    public String getEan() { return ean; }
    public String getTitle() { return title; }
    public String getBrand() { return brand; }
    public BigDecimal getPrice() { return price; }
    public Double getRating() { return rating; }
    public Integer getReviewCount() { return reviewCount; }
    public Instant getSeenAt() { return seenAt; }
}
