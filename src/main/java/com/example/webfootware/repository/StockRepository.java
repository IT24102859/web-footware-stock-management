package com.example.webfootware.repository;

import com.example.webfootware.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findByItemId(String itemId);
    Optional<Stock> findBySku(String sku);
    Optional<Stock> findByBarcode(String barcode);
    List<Stock> findByType(Stock.ItemType type);
    List<Stock> findByGender(Stock.Gender gender);
    List<Stock> findByTypeAndGender(Stock.ItemType type, Stock.Gender gender);
    
    @Query("SELECT s FROM Stock s WHERE s.quantity <= COALESCE(s.reorderLevel, s.lowStockThreshold)")
    List<Stock> findLowStockItems();
    
    @Query("SELECT s FROM Stock s WHERE LOWER(s.itemName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(s.itemId) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(COALESCE(s.sku, '')) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(COALESCE(s.barcode, '')) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    List<Stock> searchByItemNameOrId(@Param("searchTerm") String searchTerm);

    @Query("SELECT s FROM Stock s WHERE (:category IS NULL OR s.type = :category) AND (:brand IS NULL OR LOWER(COALESCE(s.brand, '')) = LOWER(:brand)) AND (:size IS NULL OR LOWER(COALESCE(s.size, '')) = LOWER(:size)) AND (:colour IS NULL OR LOWER(COALESCE(s.colour, '')) = LOWER(:colour))")
    List<Stock> findWithFilters(@Param("category") Stock.ItemType category,
                                @Param("brand") String brand,
                                @Param("size") String size,
                                @Param("colour") String colour);

    @Query("SELECT DISTINCT s.brand FROM Stock s WHERE s.brand IS NOT NULL AND s.brand <> '' ORDER BY s.brand")
    List<String> findDistinctBrands();

    @Query("SELECT DISTINCT s.size FROM Stock s WHERE s.size IS NOT NULL AND s.size <> '' ORDER BY s.size")
    List<String> findDistinctSizes();

    @Query("SELECT DISTINCT s.colour FROM Stock s WHERE s.colour IS NOT NULL AND s.colour <> '' ORDER BY s.colour")
    List<String> findDistinctColours();

    boolean existsByItemId(String itemId);
    boolean existsBySku(String sku);
    boolean existsByBarcode(String barcode);
}

