package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "sales")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Sales {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String invoiceId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User salesAssistant;
    
    @Column
    private String customerName = "Walk-in Customer";
    
    @Column
    private String customerPhone;
    
    @Column
    private String customerEmail;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="customer_id") private Customer customer;
    
    @OneToMany(mappedBy = "sales", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<SalesItem> salesItems;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Payment> payments;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;
    
    @Column(precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal productDiscountAmount = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal invoiceDiscountAmount = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal promotionDiscountAmount = BigDecimal.ZERO;

    @Column(precision = 10, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(length=3) private String currencyCodeSnapshot;
    @Column(length=8) private String currencySymbolSnapshot;
    @Column(precision=5,scale=2) private BigDecimal taxRateSnapshot;
    private Boolean taxInclusiveSnapshot;
    @ManyToOne(fetch=FetchType.LAZY)@JoinColumn(name="location_id")private StoreLocation location;
    @Column(length=160)private String locationNameSnapshot;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal finalAmount;
    @Column(precision = 12, scale = 2) private BigDecimal amountReceived = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal balanceAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod = PaymentMethod.CASH;

    @Column(nullable = false)
    private boolean returned = false;

    @Enumerated(EnumType.STRING)
    @Column(name="sale_status", length=30)
    private SaleStatus saleStatus = SaleStatus.COMPLETED;

    @Enumerated(EnumType.STRING)
    @Column(name="payment_status", length=30)
    private PaymentStatus paymentStatus = PaymentStatus.PAID;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promotion_id")
    private Promotion promotion;
    
    @Column(nullable = false)
    private LocalDateTime saleDate = LocalDateTime.now();
    
    @Column(length = 1000)
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist void created(){if(createdAt==null)createdAt=LocalDateTime.now();updatedAt=LocalDateTime.now();}
    @PreUpdate void updated(){updatedAt=LocalDateTime.now();}

    public enum PaymentMethod {
        CASH, CARD, BANK_TRANSFER, ONLINE, ONLINE_PAYMENT
    }
}
