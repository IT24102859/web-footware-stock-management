package com.example.webfootware.dto;
import com.example.webfootware.entity.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
@Data
public class PromotionForm {
    private Long id;
    @NotBlank(message = "Promotion name is required.")
    @Size(max = 150, message = "Promotion name must not exceed 150 characters.")
    private String promotionName;
    @Size(max = 1000, message = "Description must not exceed 1000 characters.")
    private String description;
    @NotNull(message = "Promotion type is required.") private PromotionType promotionType;
    @NotNull(message = "Discount value is required.")
    @DecimalMin(value = "0.0", inclusive = true, message = "Discount value cannot be negative.")
    private BigDecimal discountValue;
    @DecimalMin(value = "0.0", inclusive = true, message = "Minimum purchase amount cannot be negative.")
    private BigDecimal minimumPurchaseAmount = BigDecimal.ZERO;
    @DecimalMin(value = "0.0", inclusive = true, message = "Maximum discount amount cannot be negative.")
    private BigDecimal maximumDiscountAmount;
    @NotNull(message = "Start date and time are required.") private LocalDateTime startDateTime;
    @NotNull(message = "End date and time are required.") private LocalDateTime endDateTime;
    @Min(value = 0, message = "Usage limit cannot be negative.") private Integer usageLimit;
    private boolean combinable;
    @NotNull private PromotionStatus status = PromotionStatus.DRAFT;
    private Set<Long> productIds = new HashSet<>();
    private Set<Long> categoryIds = new HashSet<>();
    private Set<Long> brandIds = new HashSet<>();

    @AssertTrue(message = "Discount percentage must be between 0 and 100.")
    public boolean isDiscountValueValidForType() {
        if (promotionType == null || discountValue == null) return true;
        boolean percentage = promotionType == PromotionType.PERCENTAGE_DISCOUNT
                || promotionType == PromotionType.PRODUCT_DISCOUNT
                || promotionType == PromotionType.CATEGORY_DISCOUNT
                || promotionType == PromotionType.BRAND_DISCOUNT;
        return !percentage || discountValue.compareTo(BigDecimal.valueOf(100)) <= 0;
    }

    @AssertTrue(message = "End date must be later than start date.")
    public boolean isDateRangeValid() {
        return startDateTime == null || endDateTime == null || endDateTime.isAfter(startDateTime);
    }
}
