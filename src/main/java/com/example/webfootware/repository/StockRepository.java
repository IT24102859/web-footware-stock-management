package com.example.webfootware.repository;

import com.example.webfootware.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.example.webfootware.entity.StockStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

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
    boolean existsByProductId(Long productId);
    Optional<Stock> findByProductId(Long productId);
    boolean existsByVariantId(Long variantId);
    Optional<Stock> findByVariantId(Long variantId);
    Optional<Stock> findByVariantIdAndLocationId(Long variantId,Long locationId);
    boolean existsByVariantIdAndLocationId(Long variantId,Long locationId);
    List<Stock> findByLocationId(Long locationId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from Stock s join fetch s.variant where s.variant.id=:variantId and s.location.id=:locationId") Optional<Stock> findLocationStockForUpdate(@Param("variantId")Long variantId,@Param("locationId")Long locationId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s left join fetch s.variant where s.id=:id")
    Optional<Stock> findLockedById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s join fetch s.product p left join fetch s.variant where s.id=:id")
    Optional<Stock> findByIdForUpdate(@Param("id") Long id);

    @Query("select s from Stock s join fetch s.product p join fetch p.category join fetch p.brand join fetch p.supplier left join fetch s.variant where s.id = :id")
    Optional<Stock> findInventoryById(@Param("id") Long id);

    @Query("select s from Stock s join s.product p left join s.variant v where " +
            "(:search is null or :search = '' or lower(p.productName) like lower(concat('%',:search,'%')) " +
            "or lower(p.productCode) like lower(concat('%',:search,'%')) or lower(coalesce(v.sku,p.sku)) like lower(concat('%',:search,'%')) " +
            "or lower(coalesce(v.barcode,p.barcode,'')) like lower(concat('%',:search,'%')) " +
            "or lower(coalesce(v.variantCode,'')) like lower(concat('%',:search,'%')) " +
            "or lower(coalesce(v.size,p.size,'')) like lower(concat('%',:search,'%')) " +
            "or lower(coalesce(v.colour,p.colour,'')) like lower(concat('%',:search,'%'))) " +
            "and (:categoryId is null or p.category.id=:categoryId) and (:brandId is null or p.brand.id=:brandId) " +
            "and (:supplierId is null or p.supplier.id=:supplierId) and (:status is null or s.inventoryStatus=:status)")
    Page<Stock> searchInventory(@Param("search") String search, @Param("categoryId") Long categoryId,
                                @Param("brandId") Long brandId, @Param("supplierId") Long supplierId,
                                @Param("status") StockStatus status, Pageable pageable);

    @Query("select coalesce(sum(s.availableQuantity),0) from Stock s where s.product is not null")
    long totalAvailableQuantity();
    @Query("select coalesce(sum(s.damagedQuantity),0) from Stock s where s.product is not null")
    long totalDamagedQuantity();
    @Query("select coalesce(sum(s.inventoryValue),0) from Stock s where s.product is not null")
    java.math.BigDecimal totalInventoryValue();
    long countByProductIsNotNull();
    long countByInventoryStatusAndProductIsNotNull(StockStatus status);
}

