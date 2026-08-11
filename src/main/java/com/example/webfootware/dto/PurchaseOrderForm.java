package com.example.webfootware.dto;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;import lombok.Getter;import lombok.Setter;import java.math.BigDecimal;import java.time.LocalDate;import java.util.*;
@Getter @Setter public class PurchaseOrderForm {
 @NotNull(message="Supplier is required") private Long supplierId;
 @NotNull private LocalDate orderDate=LocalDate.now(); @NotNull private LocalDate expectedDeliveryDate;
 @PositiveOrZero private BigDecimal discountAmount=BigDecimal.ZERO; @PositiveOrZero private BigDecimal taxAmount=BigDecimal.ZERO; @PositiveOrZero private BigDecimal shippingAmount=BigDecimal.ZERO;
 @Size(max=1000) private String notes; @NotEmpty(message="Add at least one purchase item") @Valid private List<Item> items=new ArrayList<>();
 @Getter @Setter public static class Item {@NotNull private Long stockId;@NotNull @Positive private Integer quantity;@NotNull @DecimalMin("0.01") private BigDecimal unitCost;@PositiveOrZero private BigDecimal discountAmount=BigDecimal.ZERO;@PositiveOrZero private BigDecimal taxAmount=BigDecimal.ZERO;}
}
