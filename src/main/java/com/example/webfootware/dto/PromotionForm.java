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
    @NotBlank private String promotionName;
    private String description;
    @NotNull private PromotionType promotionType;
    @NotNull @DecimalMin("0.0") private BigDecimal discountValue;
    @DecimalMin("0.0") private BigDecimal minimumPurchaseAmount = BigDecimal.ZERO;
    @DecimalMin("0.0") private BigDecimal maximumDiscountAmount;
    @NotNull private LocalDateTime startDateTime;
    @NotNull private LocalDateTime endDateTime;
    @Min(0) private Integer usageLimit;
    private boolean combinable;
    @NotNull private PromotionStatus status = PromotionStatus.DRAFT;
    private Set<Long> productIds = new HashSet<>();
    private Set<Long> categoryIds = new HashSet<>();
    private Set<Long> brandIds = new HashSet<>();
}
