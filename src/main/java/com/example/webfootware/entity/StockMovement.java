package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="stock_movements") @Getter @Setter
public class StockMovement {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="stock_id",nullable=false) private Stock stock;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="variant_id") private ProductVariant variant;
    @ManyToOne(fetch=FetchType.LAZY)@JoinColumn(name="location_id")private StoreLocation location;
    @Column(length=80)private String referenceNumber;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="updated_by",nullable=false) private User updatedBy;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="sale_id") private Sales sale;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private StockMovementType movementType;
    @Column(nullable=false) private Integer quantityChange;
    @Column(nullable=false) private Integer quantityBefore;
    @Column(nullable=false) private Integer quantityAfter;
    @Column(nullable=false,length=500) private String reason;
    @Column(nullable=false) private LocalDateTime createdAt;
}
