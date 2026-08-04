package com.example.webfootware.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StockSettingsForm {
    @NotNull @Min(value = 0, message = "Minimum stock level cannot be negative")
    private Integer minimumStockLevel;
    @NotNull @Min(value = 0, message = "Reorder level cannot be negative")
    private Integer reorderLevel;
    private String storageLocation;
}
