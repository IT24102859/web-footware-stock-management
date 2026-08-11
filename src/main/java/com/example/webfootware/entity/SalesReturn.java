package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "sales_returns")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SalesReturn {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String returnId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sales_id", nullable = false)
    private Sales sales;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sales_item_id", nullable = false)
    private SalesItem salesItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_by", nullable = false)
    private User processedBy;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal refundAmount;
    @Enumerated(EnumType.STRING) @Column(name="return_condition",length=30) private ReturnCondition condition = ReturnCondition.RESTOCKABLE;
    @Enumerated(EnumType.STRING) @Column(length=30) private RefundMethod refundMethod = RefundMethod.CASH;
    @Column(length=100) private String refundReference;

    @Column(nullable = false)
    private LocalDateTime returnDate = LocalDateTime.now();

    @Column(length = 1000)
    private String reason;
}
