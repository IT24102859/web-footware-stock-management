package com.example.webfootware.entity;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;import java.math.BigDecimal;import java.time.*;import java.util.*;
@Entity @Table(name="supplier_invoices",uniqueConstraints=@UniqueConstraint(name="uk_supplier_invoice",columnNames={"supplier_id","invoice_number"})) @Getter @Setter
public class SupplierInvoice {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="invoice_number",nullable=false,length=100) private String invoiceNumber;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="supplier_id",nullable=false) private Supplier supplier;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="purchase_id",nullable=false) private Purchase purchaseOrder;
 private LocalDate invoiceDate; private LocalDate dueDate;
 @Column(precision=12,scale=2) private BigDecimal subtotal=BigDecimal.ZERO;
 @Column(precision=12,scale=2) private BigDecimal taxAmount=BigDecimal.ZERO;
 @Column(precision=12,scale=2) private BigDecimal discountAmount=BigDecimal.ZERO;
 @Column(precision=12,scale=2) private BigDecimal totalAmount=BigDecimal.ZERO;
 @Column(precision=12,scale=2) private BigDecimal paidAmount=BigDecimal.ZERO;
 @Column(precision=12,scale=2) private BigDecimal outstandingAmount=BigDecimal.ZERO;
 @Enumerated(EnumType.STRING) private SupplierPaymentStatus paymentStatus=SupplierPaymentStatus.UNPAID;
 @Column(length=1000) private String notes; private LocalDateTime createdAt;
 @OneToMany(mappedBy="supplierInvoice",cascade=CascadeType.ALL) private List<SupplierPayment> payments=new ArrayList<>();
 @PrePersist void create(){if(createdAt==null)createdAt=LocalDateTime.now();}
}
