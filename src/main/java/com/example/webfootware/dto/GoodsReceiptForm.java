package com.example.webfootware.dto;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;import lombok.Getter;import lombok.Setter;import java.util.*;
@Getter @Setter public class GoodsReceiptForm {
 @NotBlank private String submissionToken; @Size(max=100) private String deliveryNoteNumber;@Size(max=1000) private String remarks;
 @NotEmpty @Valid private List<Item> items=new ArrayList<>();
 @Getter @Setter public static class Item {@NotNull private Long purchaseItemId;@NotNull @PositiveOrZero private Integer deliveredQuantity=0;@NotNull @PositiveOrZero private Integer acceptedQuantity=0;@NotNull @PositiveOrZero private Integer damagedQuantity=0;@NotNull @PositiveOrZero private Integer rejectedQuantity=0;@Size(max=500) private String notes;}
}
