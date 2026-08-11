package com.example.webfootware.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InitialStockForm {
    @NotNull(message = "Product variant is required")
    private Long variantId;
    @NotNull(message = "Available quantity is required")
    @Min(value = 0, message = "Available quantity cannot be negative")
    private Integer availableQuantity = 0;
    @Min(value = 0, message = "Reserved quantity cannot be negative")
    private Integer reservedQuantity = 0;
    @Min(value = 0, message = "Damaged quantity cannot be negative")
    private Integer damagedQuantity = 0;
    @NotBlank(message = "A reason is required")
    private String reason;
}
