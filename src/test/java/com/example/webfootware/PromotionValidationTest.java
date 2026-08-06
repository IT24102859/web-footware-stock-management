package com.example.webfootware;

import com.example.webfootware.dto.PromotionForm;
import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import com.example.webfootware.service.PromotionService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class PromotionValidationTest {
    private Validator validator;
    private PromotionRepository promotions;
    private ProductRepository products;
    private PromotionService service;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
        promotions = mock(PromotionRepository.class);
        products = mock(ProductRepository.class);
        service = new PromotionService(promotions, products, mock(CategoryRepository.class),
                mock(BrandRepository.class), mock(SalesRepository.class));
    }

    @Test
    void rejectsSubmittedInvalidScalarValuesAndDateRange() {
        PromotionForm form = baseForm();
        form.setPromotionName(" ");
        form.setDiscountValue(new BigDecimal("120"));
        form.setMinimumPurchaseAmount(new BigDecimal("-500"));
        form.setMaximumDiscountAmount(new BigDecimal("-1"));
        form.setUsageLimit(-5);
        form.setEndDateTime(form.getStartDateTime().minusHours(1));

        Set<String> messages = validator.validate(form).stream().map(v -> v.getMessage()).collect(java.util.stream.Collectors.toSet());

        assertThat(messages).contains(
                "Promotion name is required.",
                "Discount percentage must be between 0 and 100.",
                "Minimum purchase amount cannot be negative.",
                "Maximum discount amount cannot be negative.",
                "Usage limit cannot be negative.",
                "End date must be later than start date.");
    }

    @Test
    void acceptsPercentageBoundaryValues() {
        PromotionForm zero = baseForm();
        zero.setDiscountValue(BigDecimal.ZERO);
        PromotionForm hundred = baseForm();
        hundred.setDiscountValue(new BigDecimal("100"));

        assertThat(validator.validate(zero)).isEmpty();
        assertThat(validator.validate(hundred)).isEmpty();
    }

    @Test
    void requiresAtLeastOnePromotionTarget() {
        PromotionForm form = baseForm();
        form.setProductIds(Set.of());

        assertThatThrownBy(() -> service.create(form, new User()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Select at least one product, category, or brand.");
    }

    @Test
    void rejectsInactiveSelectedProduct() {
        PromotionForm form = baseForm();
        Product inactive = new Product();
        inactive.setId(10L);
        inactive.setStatus(ProductStatus.INACTIVE);
        when(promotions.findTopByPromotionCodeStartingWithOrderByPromotionCodeDesc("PROM-")).thenReturn(Optional.empty());
        when(products.findAllById(Set.of(10L))).thenReturn(List.of(inactive));

        assertThatThrownBy(() -> service.create(form, new User()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Inactive or discontinued products cannot be selected for a promotion.");
        verify(promotions, never()).save(any());
    }

    @Test
    void rejectsExpiredPromotionMarkedActive() {
        PromotionForm form = baseForm();
        form.setStartDateTime(LocalDateTime.now().minusDays(3));
        form.setEndDateTime(LocalDateTime.now().minusDays(1));
        form.setStatus(PromotionStatus.ACTIVE);

        assertThatThrownBy(() -> service.create(form, new User()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("An expired promotion cannot be marked ACTIVE.");
        verify(promotions, never()).save(any());
    }

    private PromotionForm baseForm() {
        PromotionForm form = new PromotionForm();
        form.setPromotionName("Summer footwear offer");
        form.setPromotionType(PromotionType.PERCENTAGE_DISCOUNT);
        form.setDiscountValue(new BigDecimal("10"));
        form.setMinimumPurchaseAmount(BigDecimal.ZERO);
        form.setStartDateTime(LocalDateTime.now().plusHours(1));
        form.setEndDateTime(LocalDateTime.now().plusDays(2));
        form.setStatus(PromotionStatus.DRAFT);
        form.setProductIds(Set.of(10L));
        return form;
    }
}
