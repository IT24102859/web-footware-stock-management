package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "purchases")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Purchase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String purchaseId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;
    @ManyToOne(fetch=FetchType.LAZY)@JoinColumn(name="deliver_to_location_id")private StoreLocation deliverToLocation;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User shopManager;
    
    @OneToMany(mappedBy = "purchase", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PurchaseItem> purchaseItems;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(precision = 12, scale = 2) private BigDecimal subtotal = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal shippingAmount = BigDecimal.ZERO;
    
    @Column(nullable = false)
    private LocalDateTime purchaseDate = LocalDateTime.now();
    private LocalDate orderDate;
    private LocalDate expectedDeliveryDate;
    
    @Column(length = 1000)
    private String notes;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PurchaseStatus status = PurchaseStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "approved_by") private User approvedBy;
    private LocalDateTime approvedAt;
    private LocalDateTime submittedAt;
    private LocalDateTime sentAt;
    private LocalDateTime receivedAt;
    private LocalDateTime closedAt;
    @Column(length = 500) private String rejectionReason;
    @Enumerated(EnumType.STRING) private SupplierPaymentStatus paymentStatus = SupplierPaymentStatus.UNPAID;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    public enum PurchaseStatus {
        PENDING, COMPLETED, DRAFT, PENDING_APPROVAL, APPROVED, REJECTED,
        SENT_TO_SUPPLIER, PARTIALLY_RECEIVED, FULLY_RECEIVED, CANCELLED, CLOSED
    }

    @PrePersist void beforeInsert(){if(createdAt==null)createdAt=LocalDateTime.now();if(orderDate==null)orderDate=LocalDate.now();updatedAt=LocalDateTime.now();}
    @PreUpdate void beforeUpdate(){updatedAt=LocalDateTime.now();}
}

