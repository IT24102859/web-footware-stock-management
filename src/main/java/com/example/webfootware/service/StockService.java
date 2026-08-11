package com.example.webfootware.service;

import com.example.webfootware.entity.Stock;
import com.example.webfootware.repository.StockRepository;
import com.example.webfootware.repository.ProductRepository;
import com.example.webfootware.repository.ProductVariantRepository;
import com.example.webfootware.dto.*;
import com.example.webfootware.entity.*;
import org.springframework.data.domain.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class StockService {
    @Autowired
    private StockRepository stockRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private ProductVariantRepository variantRepository;

    @Transactional(readOnly = true)
    public Page<Stock> searchInventory(String search, Long categoryId, Long brandId, Long supplierId,
                                       StockStatus status, Pageable pageable) {
        return stockRepository.searchInventory(search, categoryId, brandId, supplierId, status, pageable);
    }

    @Transactional(readOnly = true)
    public Stock getInventory(Long id) {
        return stockRepository.findInventoryById(id)
                .orElseThrow(() -> new IllegalArgumentException("Stock record not found"));
    }

    @Transactional(readOnly = true)
    public List<ProductVariant> variantsWithoutStock() {
        return variantRepository.findByProductStatusAndStatusOrderByProductProductNameAscSizeAscColourAsc(
                        ProductStatus.ACTIVE, ProductStatus.ACTIVE).stream()
                .filter(v -> !v.getProduct().isDeleted())
                .filter(v -> !stockRepository.existsByVariantId(v.getId())).toList();
    }

    @Transactional
    public Stock createInitial(InitialStockForm form, User user) {
        ProductVariant variant = variantRepository.findDetailedById(form.getVariantId())
                .orElseThrow(() -> new IllegalArgumentException("Product variant not found"));
        Product product = eligibleProduct(variant.getProduct().getId());
        if (variant.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalArgumentException("Stock can be created only for an active variant");
        }
        if (stockRepository.existsByVariantId(variant.getId())) {
            throw new IllegalArgumentException("This product variant already has a stock record");
        }
        Stock stock = new Stock();
        stock.setProduct(product);
        stock.setVariant(variant);
        mirrorVariant(stock, variant);
        stock.setAvailableQuantity(form.getAvailableQuantity());
        stock.setReservedQuantity(form.getReservedQuantity());
        stock.setDamagedQuantity(form.getDamagedQuantity());
        stock.setMinimumStockLevel(variant.getMinimumStockLevel());
        stock.setReorderLevel(variant.getReorderLevel());
        stock.setStorageLocation(product.getStorageLocation());
        stock.setCreatedAt(LocalDateTime.now());
        return saveMovement(stock, StockMovementType.INITIAL, form.getReason(), user);
    }

    @Transactional
    public Stock add(Long id, StockMovementForm form, User user) {
        Stock stock = mutableStock(id);
        stock.setAvailableQuantity(stock.getAvailableQuantity() + form.getQuantity());
        return saveMovement(stock, StockMovementType.ADD, form.getReason(), user);
    }

    @Transactional
    public Stock reduce(Long id, StockMovementForm form, User user) {
        Stock stock = mutableStock(id);
        if (form.getQuantity() > stock.getAvailableQuantity()) {
            throw new IllegalArgumentException("Cannot reduce more than the available quantity");
        }
        stock.setAvailableQuantity(stock.getAvailableQuantity() - form.getQuantity());
        return saveMovement(stock, StockMovementType.REDUCE, form.getReason(), user);
    }

    @Transactional
    public Stock correct(Long id, StockAdjustmentForm form, User user) {
        Stock stock = mutableStock(id);
        stock.setAvailableQuantity(form.getQuantity());
        return saveMovement(stock, StockMovementType.CORRECT, form.getReason(), user);
    }

    @Transactional
    public Stock damage(Long id, StockMovementForm form, User user) {
        Stock stock = mutableStock(id);
        if (form.getQuantity() > stock.getAvailableQuantity()) {
            throw new IllegalArgumentException("Damaged quantity cannot exceed available stock");
        }
        stock.setAvailableQuantity(stock.getAvailableQuantity() - form.getQuantity());
        stock.setDamagedQuantity(stock.getDamagedQuantity() + form.getQuantity());
        return saveMovement(stock, StockMovementType.DAMAGE, form.getReason(), user);
    }

    @Transactional
    public Stock restoreDamage(Long id, StockMovementForm form, User user) {
        Stock stock = mutableStock(id);
        if (form.getQuantity() > stock.getDamagedQuantity()) {
            throw new IllegalArgumentException("Restore quantity cannot exceed damaged stock");
        }
        stock.setDamagedQuantity(stock.getDamagedQuantity() - form.getQuantity());
        stock.setAvailableQuantity(stock.getAvailableQuantity() + form.getQuantity());
        return saveMovement(stock, StockMovementType.RESTORE_DAMAGE, form.getReason(), user);
    }

    @Transactional
    public Stock updateSettings(Long id, StockSettingsForm form, User user) {
        Stock stock = getInventory(id);
        stock.setMinimumStockLevel(form.getMinimumStockLevel());
        stock.setReorderLevel(form.getReorderLevel());
        stock.setStorageLocation(form.getStorageLocation() == null ? null : form.getStorageLocation().trim());
        return saveMovement(stock, StockMovementType.SETTINGS_UPDATE, "Stock settings updated", user);
    }

    private Stock mutableStock(Long id) {
        Stock stock = getInventory(id);
        eligibleProduct(stock.getProduct().getId());
        if (stock.getVariant() != null && stock.getVariant().getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalArgumentException("Stock changes are allowed only for active variants");
        }
        if (stock.getAvailableQuantity() == null) stock.setAvailableQuantity(stock.getQuantity() == null ? 0 : stock.getQuantity());
        if (stock.getDamagedQuantity() == null) stock.setDamagedQuantity(0);
        return stock;
    }

    private Product eligibleProduct(Long id) {
        Product product = productRepository.findVisibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalArgumentException("Stock changes are allowed only for active products");
        }
        return product;
    }

    private Stock saveMovement(Stock stock, StockMovementType type, String reason, User user) {
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("A reason is required");
        if (stock.getAvailableQuantity() == null || stock.getAvailableQuantity() < 0
                || stock.getReservedQuantity() == null || stock.getReservedQuantity() < 0
                || stock.getDamagedQuantity() == null || stock.getDamagedQuantity() < 0) {
            throw new IllegalArgumentException("Stock quantities cannot be negative");
        }
        if (stock.getMinimumStockLevel() == null || stock.getMinimumStockLevel() < 0
                || stock.getReorderLevel() == null || stock.getReorderLevel() < 0) {
            throw new IllegalArgumentException("Stock levels cannot be negative");
        }
        stock.setQuantity(stock.getAvailableQuantity());
        stock.setLastMovementType(type.name());
        stock.setLastAdjustmentReason(reason.trim());
        stock.setUpdatedBy(user);
        stock.setLastUpdatedAt(LocalDateTime.now());
        stock.setUpdatedAt(stock.getLastUpdatedAt());
        return stockRepository.save(stock);
    }

    private void mirrorVariant(Stock stock, ProductVariant variant) {
        Product product = variant.getProduct();
        stock.setItemId(variant.getVariantCode() == null ? product.getProductCode() + "-V" + variant.getId() : variant.getVariantCode());
        stock.setSku(variant.getSku());
        stock.setBarcode(variant.getBarcode());
        stock.setItemName(product.getProductName());
        stock.setProductDescription(product.getDescription());
        stock.setType(mapType(product.getFootwearType()));
        stock.setGender(product.getGender() == com.example.webfootware.entity.Gender.WOMEN ? Stock.Gender.WOMEN : Stock.Gender.MEN);
        stock.setQuantity(0);
        stock.setPrice(variant.getSellingPrice());
        stock.setSellingPrice(variant.getSellingPrice());
        stock.setCostPrice(variant.getCostPrice());
        stock.setBrand(product.getBrand().getBrandName());
        stock.setSize(variant.getDisplaySize());
        stock.setColour(variant.getColour());
        stock.setStorageLocation(variant.getStorageLocation() == null ? product.getStorageLocation() : variant.getStorageLocation());
        stock.setSupplier(product.getSupplier());
        stock.setImagePath(product.getImagePath());
        stock.setProductStatus(Stock.ProductStatus.ACTIVE);
    }

    private Stock.ItemType mapType(FootwearType type) {
        if (type == FootwearType.SANDALS) return Stock.ItemType.SANDALS;
        if (type == FootwearType.SLIPPERS) return Stock.ItemType.SLIPPERS;
        return Stock.ItemType.SHOES;
    }

    public long totalProducts() { return stockRepository.countByProductIsNotNull(); }
    public long totalAvailable() { return stockRepository.totalAvailableQuantity(); }
    public long totalDamaged() { return stockRepository.totalDamagedQuantity(); }
    public BigDecimal totalValue() { return stockRepository.totalInventoryValue(); }
    public long count(StockStatus status) { return stockRepository.countByInventoryStatusAndProductIsNotNull(status); }

    public Stock prepareNewStock(Stock stock) {
        normalizeProductFields(stock);
        if (stock.getItemId() == null || stock.getItemId().isBlank()) {
            stock.setItemId("ITEM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        if (stock.getSku() == null || stock.getSku().isBlank()) {
            stock.setSku(generateSku(stock));
        }
        if (stock.getBarcode() == null || stock.getBarcode().isBlank()) {
            stock.setBarcode(stock.getSku().replace("-", ""));
        }
        validateStock(stock, null);
        stock.setCreatedAt(LocalDateTime.now());
        stock.setUpdatedAt(LocalDateTime.now());
        return stock;
    }

    public Stock createStock(Stock stock) {
        return stockRepository.save(prepareNewStock(stock));
    }

    public Stock updateExistingStock(Stock source) {
        Stock existing = stockRepository.findById(source.getId())
                .orElseThrow(() -> new IllegalArgumentException("Stock item not found"));
        normalizeProductFields(source);
        validateStock(source, existing.getId());

        existing.setItemName(source.getItemName());
        existing.setSku(source.getSku());
        existing.setBarcode(source.getBarcode());
        existing.setProductDescription(source.getProductDescription());
        existing.setType(source.getType());
        existing.setGender(source.getGender());
        existing.setQuantity(source.getQuantity());
        existing.setPrice(source.getPrice());
        existing.setCostPrice(source.getCostPrice());
        existing.setSellingPrice(source.getSellingPrice());
        existing.setBrand(source.getBrand());
        existing.setSize(source.getSize());
        existing.setColour(source.getColour());
        existing.setSupplier(source.getSupplier());
        existing.setImagePath(source.getImagePath());
        existing.setLowStockThreshold(source.getLowStockThreshold());
        existing.setReorderLevel(source.getReorderLevel());
        existing.setStorageLocation(source.getStorageLocation());
        existing.setProductStatus(source.getProductStatus());
        existing.setUpdatedAt(LocalDateTime.now());
        return stockRepository.save(existing);
    }

    public List<Stock> search(String search) {
        if (search == null || search.isBlank()) {
            return stockRepository.findAll();
        }
        return stockRepository.searchByItemNameOrId(search);
    }

    public void validateStock(Stock stock, Long existingId) {
        if (stock.getItemName() == null || stock.getItemName().isBlank()) {
            throw new IllegalArgumentException("Product name is required");
        }
        if (stock.getType() == null) {
            throw new IllegalArgumentException("Category is required");
        }
        if (stock.getGender() == null) {
            throw new IllegalArgumentException("Gender is required");
        }
        if (stock.getQuantity() == null || stock.getQuantity() < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        if (stock.getPrice() == null || stock.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Selling price cannot be negative");
        }
        if (stock.getCostPrice() != null && stock.getCostPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Cost price cannot be negative");
        }
        if (stock.getLowStockThreshold() != null && stock.getLowStockThreshold() < 0) {
            throw new IllegalArgumentException("Minimum stock level cannot be negative");
        }
        if (stock.getReorderLevel() != null && stock.getReorderLevel() < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative");
        }
        ensureUniqueSku(stock, existingId);
        ensureUniqueBarcode(stock, existingId);
    }

    public String generateSku(Stock stock) {
        String category = stock.getType() == null ? "GEN" : stock.getType().name().substring(0, Math.min(3, stock.getType().name().length()));
        String name = stock.getItemName() == null ? "ITEM" : stock.getItemName().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (name.length() > 8) {
            name = name.substring(0, 8);
        }
        return category + "-" + name + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private void normalizeProductFields(Stock stock) {
        if (stock.getSellingPrice() == null) {
            stock.setSellingPrice(stock.getPrice());
        }
        if (stock.getPrice() == null && stock.getSellingPrice() != null) {
            stock.setPrice(stock.getSellingPrice());
        }
        if (stock.getCostPrice() == null) {
            stock.setCostPrice(BigDecimal.ZERO);
        }
        if (stock.getLowStockThreshold() == null) {
            stock.setLowStockThreshold(10);
        }
        if (stock.getReorderLevel() == null) {
            stock.setReorderLevel(stock.getLowStockThreshold());
        }
        if (stock.getProductStatus() == null) {
            stock.setProductStatus(Stock.ProductStatus.ACTIVE);
        }
    }

    private void ensureUniqueSku(Stock stock, Long existingId) {
        if (stock.getSku() == null || stock.getSku().isBlank()) {
            return;
        }
        stockRepository.findBySku(stock.getSku()).ifPresent(existing -> {
            if (existingId == null || !existing.getId().equals(existingId)) {
                throw new IllegalArgumentException("SKU already exists: " + stock.getSku());
            }
        });
    }

    private void ensureUniqueBarcode(Stock stock, Long existingId) {
        if (stock.getBarcode() == null || stock.getBarcode().isBlank()) {
            return;
        }
        stockRepository.findByBarcode(stock.getBarcode()).ifPresent(existing -> {
            if (existingId == null || !existing.getId().equals(existingId)) {
                throw new IllegalArgumentException("Barcode already exists: " + stock.getBarcode());
            }
        });
    }
}
