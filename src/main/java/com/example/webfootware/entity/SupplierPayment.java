package com.example.webfootware.entity;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;import java.math.BigDecimal;import java.time.*;
@Entity @Table(name="supplier_payments") @Getter @Setter
public class SupplierPayment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=30) private String paymentReference;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="invoice_id",nullable=false) private SupplierInvoice supplierInvoice;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="supplier_id",nullable=false) private Supplier supplier;
 @Column(nullable=false) private LocalDate paymentDate;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private SupplierPaymentMethod paymentMethod;
 @Column(length=100) private String referenceNumber; @Column(length=500) private String notes;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="recorded_by",nullable=false) private User recordedBy;
 private LocalDateTime createdAt; @PrePersist void create(){if(createdAt==null)createdAt=LocalDateTime.now();}
}
