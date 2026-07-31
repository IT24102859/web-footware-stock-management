package com.example.webfootware.service;

import com.example.webfootware.entity.Stock;
import com.example.webfootware.repository.StockRepository;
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
