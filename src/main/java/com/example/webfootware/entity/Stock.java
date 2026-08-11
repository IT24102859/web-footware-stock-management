package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stocks", uniqueConstraints=@UniqueConstraint(name="uk_stock_variant_location",columnNames={"variant_id","location_id"}),indexes=@Index(name="ix_stock_location",columnList="location_id"))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Stock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="location_id") private StoreLocation location;
    @Column(name="storage_bin",length=100) private String storageBin;

    @Column(name = "available_quantity")
    private Integer availableQuantity;

    @Column(name = "reserved_quantity")
    private Integer reservedQuantity = 0;

    @Column(name = "damaged_quantity")
    private Integer damagedQuantity = 0;

    @Column(name = "minimum_stock_level")
    private Integer minimumStockLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "stock_status", length = 20)
    private StockStatus inventoryStatus;

    @Column(name = "inventory_value", precision = 16, scale = 2)
    private BigDecimal inventoryValue = BigDecimal.ZERO;

    @Column(name = "last_updated_at")
    private LocalDateTime lastUpdatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "last_movement_type", length = 30)
    private String lastMovementType;

    @Column(name = "last_adjustment_reason", length = 500)
    private String lastAdjustmentReason;
    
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
        if (inventoryStatus != null) {
            return inventoryStatus.name().replace('_', ' ');
        }
        if (isOutOfStock()) {
            return "Out of Stock";
        }
        if (isLowStock()) {
            return "Low Stock";
        }
        return "In Stock";
    }

    @PrePersist
    @PreUpdate
    void calculateInventoryFields() {
        if (availableQuantity == null) availableQuantity = quantity == null ? 0 : quantity;
        quantity = availableQuantity;
        if (reservedQuantity == null) reservedQuantity = 0;
        if (damagedQuantity == null) damagedQuantity = 0;
        if (minimumStockLevel == null) minimumStockLevel = lowStockThreshold == null ? 0 : lowStockThreshold;
        lowStockThreshold = minimumStockLevel;
        int threshold = reorderLevel == null ? 0 : reorderLevel;
        inventoryStatus = availableQuantity == 0 ? StockStatus.OUT_OF_STOCK
                : availableQuantity <= threshold ? StockStatus.LOW_STOCK : StockStatus.IN_STOCK;
        BigDecimal unitCost = variant != null && variant.getCostPrice() != null ? variant.getCostPrice()
                : product != null && product.getCostPrice() != null ? product.getCostPrice() : costPrice;
        inventoryValue = (unitCost == null ? BigDecimal.ZERO : unitCost)
                .multiply(BigDecimal.valueOf(availableQuantity));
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

