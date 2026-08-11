package com.example.webfootware.dto;

import com.example.webfootware.entity.ProductStatus;
import com.example.webfootware.entity.SizeSystem;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductVariantForm {
    private Long id;

    private String variantCode;

    @NotNull(message = "Size system is required")
    private SizeSystem sizeSystem = SizeSystem.EU;

    @NotNull(message = "Size is required")
    @DecimalMin(value = "0.01", message = "Size must be greater than zero")
    @Digits(integer = 3, fraction = 2, message = "Enter a valid footwear size")
    private BigDecimal sizeValue;

    @Size(max = 40)
    private String size;

    @NotBlank(message = "Colour is required")
    @Size(max = 80)
    private String colour;

    @Size(max = 80)
    private String sku;

    @Pattern(regexp = "^$|^[A-Za-z0-9-]{4,100}$", message = "Barcode must contain 4 to 100 letters, numbers, or hyphens")
    private String barcode;

    @NotNull(message = "Cost price is required")
    @DecimalMin(value = "0.01", message = "Cost price must be greater than zero")
    private BigDecimal costPrice;

    @NotNull(message = "Selling price is required")
    @DecimalMin(value = "0.01", message = "Selling price must be greater than zero")
    private BigDecimal sellingPrice;

    @NotNull
    @Min(value = 0, message = "Minimum stock level cannot be negative")
    private Integer minimumStockLevel = 0;

    @NotNull
    @Min(value = 0, message = "Reorder level cannot be negative")
    private Integer reorderLevel = 0;

    @Size(max = 150)
    private String storageLocation;

    @NotNull
    private ProductStatus status = ProductStatus.ACTIVE;
}
