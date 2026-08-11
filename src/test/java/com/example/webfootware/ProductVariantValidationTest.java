package com.example.webfootware;

import com.example.webfootware.dto.ProductVariantForm;
import com.example.webfootware.entity.SizeSystem;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProductVariantValidationTest {
    private static Validator validator;

    @BeforeAll
    static void setup() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsValidFootwearVariant() {
        assertThat(validator.validate(valid())).isEmpty();
    }

    @Test
    void rejectsMissingStructuredSizeAndColour() {
        ProductVariantForm form = valid();
        form.setSizeValue(null);
        form.setColour(null);
        assertThat(validator.validate(form)).extracting(v -> v.getPropertyPath().toString())
                .contains("sizeValue", "colour");
    }

    @Test
    void rejectsNegativePricesAndStockLevels() {
        ProductVariantForm form = valid();
        form.setCostPrice(new BigDecimal("-0.01"));
        form.setSellingPrice(new BigDecimal("-1"));
        form.setMinimumStockLevel(-1);
        form.setReorderLevel(-1);
        assertThat(validator.validate(form)).hasSize(4);
    }

    @Test
    void rejectsZeroPricesAndMalformedBarcode() {
        ProductVariantForm form = valid();
        form.setCostPrice(BigDecimal.ZERO);
        form.setSellingPrice(BigDecimal.ZERO);
        form.setBarcode("not a valid barcode!");
        assertThat(validator.validate(form)).extracting(v -> v.getPropertyPath().toString())
                .contains("costPrice", "sellingPrice", "barcode");
    }

    private ProductVariantForm valid() {
        ProductVariantForm form = new ProductVariantForm();
        form.setSizeSystem(SizeSystem.EU);
        form.setSizeValue(new BigDecimal("42"));
        form.setColour("Black");
        form.setSku("NK-AM270-42-BLK");
        form.setCostPrice(new BigDecimal("18500"));
        form.setSellingPrice(new BigDecimal("24990"));
        form.setMinimumStockLevel(5);
        form.setReorderLevel(10);
        return form;
    }
}
