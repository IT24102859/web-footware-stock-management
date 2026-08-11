package com.example.webfootware.entity;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;import java.math.BigDecimal;
@Entity @Table(name="goods_received_note_items") @Getter @Setter
public class GoodsReceivedNoteItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="grn_id",nullable=false) private GoodsReceivedNote goodsReceivedNote;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="purchase_item_id",nullable=false) private PurchaseItem purchaseItem;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="variant_id",nullable=false) private ProductVariant productVariant;
 private Integer orderedQuantity; private Integer acceptedQuantity; private Integer damagedQuantity; private Integer rejectedQuantity;
 @Column(precision=12,scale=2) private BigDecimal unitCost;
 @Column(length=500) private String notes;
}
