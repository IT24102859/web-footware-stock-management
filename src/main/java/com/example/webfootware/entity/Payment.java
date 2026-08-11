package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name="payments") @Getter @Setter
public class Payment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="sale_id",nullable=false) private Sales sale;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private Sales.PaymentMethod method;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private PaymentType type;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private PaymentStatus status;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
    @Column(name="reference_number",length=100) private String referenceNumber;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="processed_by") private User processedBy;
    @Column(nullable=false) private LocalDateTime processedAt;
}
