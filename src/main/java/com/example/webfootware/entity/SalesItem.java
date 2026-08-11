package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "sales_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SalesItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sales_id", nullable = false)
    private Sales sales;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name="variant_id") private ProductVariant productVariant;
    @Column(length=255) private String productNameSnapshot;
    @Column(length=100) private String skuSnapshot;
    @Column(length=50) private String sizeSnapshot;
    @Column(length=100) private String colourSnapshot;
    
    @Column(nullable = false)
    private Integer quantity;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "cost_price_snapshot", precision = 12, scale = 2)
    private BigDecimal costPriceSnapshot;
    @Column(precision=12,scale=2) private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(precision=12,scale=2) private BigDecimal promotionDiscountAmount = BigDecimal.ZERO;
    @Column(precision=12,scale=2) private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(precision=12,scale=2) private BigDecimal lineTotal;
}

