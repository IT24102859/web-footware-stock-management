package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "promotions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Promotion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "promotion_code", unique = true, length = 20)
    private String promotionCode;

    @Enumerated(EnumType.STRING) @Column(name = "promotion_type", length = 30)
    private PromotionType promotionType;

    @Column(name = "discount_value", precision = 12, scale = 2)
    private BigDecimal discountValue;

    @Column(name = "minimum_purchase_amount", precision = 12, scale = 2)
    private BigDecimal minimumPurchaseAmount = BigDecimal.ZERO;

    @Column(name = "maximum_discount_amount", precision = 12, scale = 2)
    private BigDecimal maximumDiscountAmount;

    @Column(name = "start_date_time") private LocalDateTime startDateTime;
    @Column(name = "end_date_time") private LocalDateTime endDateTime;
    @Column(name = "usage_limit") private Integer usageLimit;
    @Column(name = "current_usage") private Integer currentUsage = 0;
    @Column(name = "combinable") private Boolean combinable;
    @Enumerated(EnumType.STRING) @Column(name = "promotion_status", length = 20)
    private PromotionStatus status;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToMany @JoinTable(name="promotion_products", joinColumns=@JoinColumn(name="promotion_id"), inverseJoinColumns=@JoinColumn(name="product_id"))
    private Set<Product> applicableProducts;
    @ManyToMany @JoinTable(name="promotion_categories", joinColumns=@JoinColumn(name="promotion_id"), inverseJoinColumns=@JoinColumn(name="category_id"))
    private Set<Category> applicableCategories;
    @ManyToMany @JoinTable(name="promotion_brands", joinColumns=@JoinColumn(name="promotion_id"), inverseJoinColumns=@JoinColumn(name="brand_id"))
    private Set<Brand> applicableBrands;
    
    @Column(unique = true, nullable = false)
    private String promotionId;
    
    @Column(nullable = false)
    private String promotionName;
    
    @Column(length = 1000)
    private String description;
    
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "promotion_stocks",
        joinColumns = @JoinColumn(name = "promotion_id"),
        inverseJoinColumns = @JoinColumn(name = "stock_id")
    )
    private List<Stock> applicableStocks;
    
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercentage;
    
    @Column(nullable = false)
    private LocalDate startDate;
    
    @Column(nullable = false)
    private LocalDate endDate;
    
    @Column(nullable = false)
    private Integer maxQuantity;
    
    @Column(nullable = false)
    private Integer usedQuantity = 0;
    
    @Column(nullable = false)
    private boolean active = true;
    
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @Column
    private LocalDateTime updatedAt;
    
    public boolean isCurrentlyActive() {
        if (startDateTime != null && endDateTime != null) {
            LocalDateTime now = LocalDateTime.now();
            return status == PromotionStatus.ACTIVE && !now.isBefore(startDateTime) && now.isBefore(endDateTime)
                    && (usageLimit == null || currentUsage == null || currentUsage < usageLimit);
        }
        LocalDate today = LocalDate.now();
        return active && !today.isBefore(startDate) && !today.isAfter(endDate) && usedQuantity < maxQuantity;
    }
    
    public boolean isExpired() {
        if (endDateTime != null) return LocalDateTime.now().isAfter(endDateTime);
        return LocalDate.now().isAfter(endDate);
    }

    public boolean isCombinable() { return Boolean.TRUE.equals(combinable); }

    @PrePersist @PreUpdate
    void synchronizeLegacyFields() {
        if (promotionCode == null) promotionCode = promotionId;
        if (promotionId == null) promotionId = promotionCode;
        if (promotionType == null) promotionType = PromotionType.PERCENTAGE_DISCOUNT;
        if (discountValue == null) discountValue = discountPercentage == null ? BigDecimal.ZERO : discountPercentage;
        if (discountPercentage == null) discountPercentage = promotionType == PromotionType.PERCENTAGE_DISCOUNT ? discountValue : BigDecimal.ZERO;
        if (startDateTime == null && startDate != null) startDateTime = startDate.atStartOfDay();
        if (endDateTime == null && endDate != null) endDateTime = endDate.plusDays(1).atStartOfDay();
        if (startDate == null && startDateTime != null) startDate = startDateTime.toLocalDate();
        if (endDate == null && endDateTime != null) endDate = endDateTime.toLocalDate();
        if (usageLimit == null) usageLimit = maxQuantity == null ? 0 : maxQuantity;
        if (maxQuantity == null) maxQuantity = usageLimit;
        if (currentUsage == null) currentUsage = usedQuantity == null ? 0 : usedQuantity;
        usedQuantity = currentUsage;
        if (status == null) status = active ? PromotionStatus.ACTIVE : PromotionStatus.DISABLED;
        active = status == PromotionStatus.ACTIVE || status == PromotionStatus.SCHEDULED;
        updatedAt = LocalDateTime.now();
    }
}

