package com.example.webfootware.dto;

import com.example.webfootware.entity.*;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductForm {
    private Long id;

    @NotBlank(message = "Product name is required")
    @Size(max = 150)
    private String productName;

    @Size(max = 1500)
    private String description;

    @Size(max = 80)
    private String sku;

    @Size(max = 100)
    private String barcode;

    @NotNull(message = "Category is required")
    private Long categoryId;

    @NotNull(message = "Brand is required")
    private Long brandId;

    @NotNull(message = "Supplier is required")
    private Long supplierId;

    @Size(max = 40)
    private String size;

    @Size(max = 80)
    private String colour;

    @NotNull(message = "Gender is required")
    private Gender gender;

    @NotNull(message = "Footwear type is required")
    private FootwearType footwearType;

    @NotNull(message = "Cost price is required")
    @DecimalMin(value = "0.01", message = "Cost price must be positive")
    private BigDecimal costPrice;

    @NotNull(message = "Selling price is required")
    @DecimalMin(value = "0.01", message = "Selling price must be positive")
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
