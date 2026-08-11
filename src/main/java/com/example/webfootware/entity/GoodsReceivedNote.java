package com.example.webfootware.entity;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;import java.time.*;import java.util.*;
@Entity @Table(name="goods_received_notes") @Getter @Setter
public class GoodsReceivedNote {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=25) private String grnNumber;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="purchase_id",nullable=false) private Purchase purchaseOrder;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="supplier_id",nullable=false) private Supplier supplier;
 @ManyToOne(fetch=FetchType.LAZY)@JoinColumn(name="location_id")private StoreLocation location;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="received_by",nullable=false) private User receivedBy;
 @Column(nullable=false) private LocalDateTime receivedDate;
 @Column(length=100) private String deliveryNoteNumber;
 @Column(length=1000) private String remarks;
 @Column(nullable=false,unique=true,length=80) private String submissionToken;
 @OneToMany(mappedBy="goodsReceivedNote",cascade=CascadeType.ALL,orphanRemoval=true) private List<GoodsReceivedNoteItem> items=new ArrayList<>();
 private LocalDateTime createdAt;
 @PrePersist void create(){if(receivedDate==null)receivedDate=LocalDateTime.now();if(createdAt==null)createdAt=LocalDateTime.now();}
}
