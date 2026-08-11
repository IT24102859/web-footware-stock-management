package com.example.webfootware.dto;

import com.example.webfootware.entity.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ProductForm {
    private Long id;

    @Valid
    @Size(min = 1, message = "Add at least one product variant")
    private List<ProductVariantForm> variants = new ArrayList<>();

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

    private BigDecimal costPrice;

    private BigDecimal sellingPrice;

    private Integer minimumStockLevel = 0;

    private Integer reorderLevel = 0;

    @Size(max = 150)
    private String storageLocation;

    @NotNull
    private ProductStatus status = ProductStatus.ACTIVE;
}
