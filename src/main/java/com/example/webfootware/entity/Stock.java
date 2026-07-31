package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stocks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Stock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String itemId;

    @Column
    private String sku;

    @Column
    private String barcode;
    
    @Column(nullable = false)
    private String itemName;

    @Column(length = 1000)
    private String productDescription;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ItemType type;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Gender gender;
    
    @Column(nullable = false)
    private Integer quantity;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(precision = 10, scale = 2)
    private BigDecimal costPrice = BigDecimal.ZERO;

    @Column(precision = 10, scale = 2)
    private BigDecimal sellingPrice;

    @Column
    private String brand;

    @Column
    private String size;

    @Column
    private String colour;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;
    
    @Column(length = 500)
    private String imagePath;
    
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @Column
    private LocalDateTime updatedAt;
    
    @Column(nullable = false)
    private Integer lowStockThreshold = 10;

    @Column
    private Integer reorderLevel = 10;

    @Column
    private String storageLocation;

    @Enumerated(EnumType.STRING)
    @Column
    private ProductStatus productStatus = ProductStatus.ACTIVE;
    
    public enum ItemType {
        FLIP_FLOPS, SLIPPERS, SHOES, SANDALS
    }
    
    public enum Gender {
        MEN, WOMEN
    }

    public enum ProductStatus {
        ACTIVE, DRAFT, DISCONTINUED, ARCHIVED
    }
    
    public boolean isLowStock() {
        return quantity != null && quantity <= getEffectiveReorderLevel();
    }

    public boolean isOutOfStock() {
        return quantity == null || quantity <= 0;
    }

    public String getStockStatus() {
        if (isOutOfStock()) {
            return "Out of Stock";
        }
        if (isLowStock()) {
            return "Low Stock";
        }
        return "In Stock";
    }

    public Integer getEffectiveReorderLevel() {
        if (reorderLevel != null) {
            return reorderLevel;
        }
        return lowStockThreshold == null ? 10 : lowStockThreshold;
    }

    public BigDecimal getEffectiveSellingPrice() {
        if (sellingPrice != null) {
            return sellingPrice;
        }
        return price;
    }

    public BigDecimal getEstimatedProfitMargin() {
        BigDecimal effectiveSellingPrice = getEffectiveSellingPrice();
        if (effectiveSellingPrice == null || effectiveSellingPrice.compareTo(BigDecimal.ZERO) <= 0 || costPrice == null) {
            return BigDecimal.ZERO;
        }
        return effectiveSellingPrice.subtract(costPrice)
                .multiply(BigDecimal.valueOf(100))
                .divide(effectiveSellingPrice, 2, java.math.RoundingMode.HALF_UP);
    }
}

