package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "product_variants", uniqueConstraints = {
        @UniqueConstraint(name = "uk_variant_sku", columnNames = "sku"),
        @UniqueConstraint(name = "uk_variant_product_size_colour", columnNames = {"product_id", "size", "colour"})
})
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "variant_code", length = 20)
    private String variantCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 40)
    private String size;

    @Enumerated(EnumType.STRING)
    @Column(name = "size_system", length = 12)
    private SizeSystem sizeSystem;

    @Column(name = "size_value", precision = 5, scale = 2)
    private BigDecimal sizeValue;

    @Column(nullable = false, length = 80)
    private String colour;

    @Column(nullable = false, length = 80)
    private String sku;

    @Column(length = 100)
    private String barcode;

    @Column(name = "cost_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "selling_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "minimum_stock_level", nullable = false)
    private Integer minimumStockLevel;

    @Column(name = "reorder_level", nullable = false)
    private Integer reorderLevel;

    @Column(name = "storage_location", length = 150)
    private String storageLocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStatus status = ProductStatus.ACTIVE;

    @Column(name = "legacy_migrated", nullable = false)
    private boolean legacyMigrated;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void createTimestamps() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void updateTimestamp() {
        updatedAt = LocalDateTime.now();
    }

    public BigDecimal getEstimatedProfit() {
        if (sellingPrice == null || costPrice == null) return BigDecimal.ZERO;
        return sellingPrice.subtract(costPrice);
    }

    public String getDisplaySize() {
        if (sizeSystem != null && sizeValue != null && sizeSystem != SizeSystem.OTHER) {
            return sizeSystem + " " + sizeValue.stripTrailingZeros().toPlainString();
        }
        return size;
    }
}
