package com.example.webfootware.service;

import com.example.webfootware.entity.Product;
import com.example.webfootware.entity.ProductVariant;
import com.example.webfootware.entity.Stock;
import com.example.webfootware.entity.StockMovement;
import com.example.webfootware.entity.SizeSystem;
import com.example.webfootware.repository.ProductRepository;
import com.example.webfootware.repository.ProductVariantRepository;
import com.example.webfootware.repository.StockRepository;
import com.example.webfootware.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@Order(10)
@RequiredArgsConstructor
public class ProductVariantMigrationService implements ApplicationRunner {
    private static final Pattern STRUCTURED_SIZE = Pattern.compile("(?i)^\\s*(EU|UK|US)?\\s*(\\d+(?:\\.\\d{1,2})?)\\s*$");
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final StockRepository stocks;
    private final StockMovementRepository movements;
    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (isSqlServer()) {
            removeLegacyOneStockPerProductConstraint();
            createNullableBarcodeIndex();
        }
        int created = 0;
        int linked = 0;
        int movementsLinked = 0;
        for (Product product : products.findAll()) {
            ProductVariant variant = variants.findFirstByProductIdOrderById(product.getId()).orElse(null);
            if (variant == null) {
                variant = fromLegacyProduct(product);
                variant = variants.saveAndFlush(variant);
                created++;
            }
            migrateVariantFields(variant, product);
            variants.save(variant);
            for (Stock stock : stocks.findAll().stream()
                    .filter(s -> s.getProduct() != null && product.getId().equals(s.getProduct().getId()) && s.getVariant() == null)
                    .toList()) {
                stock.setVariant(variant);
                stocks.save(stock);
                linked++;
            }
        }
        for (StockMovement movement : movements.findAll()) {
            if (movement.getVariant() == null && movement.getStock() != null && movement.getStock().getVariant() != null) {
                movement.setVariant(movement.getStock().getVariant());
                movements.save(movement);
                movementsLinked++;
            }
        }
        variants.flush();
        if (isSqlServer()) createVariantIndexes();
        if (created > 0 || linked > 0 || movementsLinked > 0) {
            log.info("Product variant migration completed: {} legacy variants created, {} stock records linked, {} movements linked",
                    created, linked, movementsLinked);
        }
    }

    private boolean isSqlServer() {
        try (var connection = java.util.Objects.requireNonNull(jdbc.getDataSource()).getConnection()) {
            return connection.getMetaData().getDatabaseProductName().toLowerCase().contains("microsoft sql server");
        } catch (java.sql.SQLException ex) {
            throw new IllegalStateException("Unable to identify the configured database", ex);
        }
    }

    private ProductVariant fromLegacyProduct(Product product) {
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSize(valueOrUnspecified(product.getSize()));
        variant.setColour(valueOrUnspecified(product.getColour()));
        variant.setSku(product.getSku());
        variant.setBarcode(blankToNull(product.getBarcode()));
        variant.setCostPrice(product.getCostPrice() == null ? BigDecimal.ZERO : product.getCostPrice());
        variant.setSellingPrice(product.getSellingPrice() == null ? BigDecimal.ZERO : product.getSellingPrice());
        variant.setMinimumStockLevel(product.getMinimumStockLevel() == null ? 0 : product.getMinimumStockLevel());
        variant.setReorderLevel(product.getReorderLevel() == null ? 0 : product.getReorderLevel());
        variant.setStorageLocation(blankToNull(product.getStorageLocation()));
        variant.setStatus(product.getStatus());
        variant.setLegacyMigrated(true);
        return variant;
    }

    private void migrateVariantFields(ProductVariant variant, Product product) {
        if (variant.getVariantCode() == null || variant.getVariantCode().isBlank()) {
            variant.setVariantCode(String.format("VAR-%06d", variant.getId()));
        }
        if (variant.getSizeSystem() == null || variant.getSizeValue() == null) {
            Matcher matcher = STRUCTURED_SIZE.matcher(valueOrUnspecified(variant.getSize()));
            if (matcher.matches()) {
                variant.setSizeSystem(matcher.group(1) == null ? SizeSystem.EU : SizeSystem.valueOf(matcher.group(1).toUpperCase()));
                variant.setSizeValue(new BigDecimal(matcher.group(2)));
            } else {
                variant.setSizeSystem(SizeSystem.OTHER);
                variant.setSizeValue(BigDecimal.ZERO);
            }
        }
        if (variant.getStorageLocation() == null) {
            variant.setStorageLocation(blankToNull(product.getStorageLocation()));
        }
    }

    private void removeLegacyOneStockPerProductConstraint() {
        jdbc.execute("""
                DECLARE @name nvarchar(128), @isConstraint bit;
                SELECT TOP 1 @name=i.name,
                    @isConstraint=CASE WHEN kc.name IS NULL THEN 0 ELSE 1 END
                FROM sys.indexes i
                JOIN sys.index_columns ic ON ic.object_id=i.object_id AND ic.index_id=i.index_id
                JOIN sys.columns c ON c.object_id=ic.object_id AND c.column_id=ic.column_id
                LEFT JOIN sys.key_constraints kc ON kc.parent_object_id=i.object_id AND kc.unique_index_id=i.index_id
                WHERE i.object_id=OBJECT_ID('stocks') AND c.name='product_id'
                  AND i.is_unique=1 AND i.is_primary_key=0;
                IF @name IS NOT NULL
                BEGIN
                    IF @isConstraint=1 EXEC('ALTER TABLE stocks DROP CONSTRAINT ['+@name+']');
                    ELSE EXEC('DROP INDEX ['+@name+'] ON stocks');
                END
                """);
    }

    private void createNullableBarcodeIndex() {
        jdbc.execute("""
                IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='ux_product_variants_barcode'
                    AND object_id=OBJECT_ID('product_variants'))
                CREATE UNIQUE INDEX ux_product_variants_barcode ON product_variants(barcode) WHERE barcode IS NOT NULL
                """);
    }

    private void createVariantIndexes() {
        jdbc.execute("""
                IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='ux_product_variants_code'
                    AND object_id=OBJECT_ID('product_variants'))
                CREATE UNIQUE INDEX ux_product_variants_code ON product_variants(variant_code)
                    WHERE variant_code IS NOT NULL
                """);
        jdbc.execute("""
                IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='ux_product_variants_structured_size'
                    AND object_id=OBJECT_ID('product_variants'))
                CREATE UNIQUE INDEX ux_product_variants_structured_size
                    ON product_variants(product_id,size_system,size_value,colour)
                    WHERE size_system IS NOT NULL AND size_value IS NOT NULL
                """);
    }

    private String valueOrUnspecified(String value) {
        String normalized = blankToNull(value);
        return normalized == null ? "Unspecified" : normalized;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
