package com.example.webfootware.repository;

import com.example.webfootware.entity.ProductStatus;
import com.example.webfootware.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import com.example.webfootware.entity.SizeSystem;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    List<ProductVariant> findByProductIdOrderBySizeAscColourAsc(Long productId);
    List<ProductVariant> findByProductStatusAndStatusOrderByProductProductNameAscSizeAscColourAsc(ProductStatus productStatus, ProductStatus status);
    Optional<ProductVariant> findFirstByProductIdOrderById(Long productId);
    Optional<ProductVariant> findTopByVariantCodeStartingWithOrderByVariantCodeDesc(String prefix);
    Optional<ProductVariant> findBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);
    boolean existsByBarcodeIgnoreCase(String barcode);
    boolean existsByBarcodeIgnoreCaseAndIdNot(String barcode, Long id);
    boolean existsByProductIdAndSizeIgnoreCaseAndColourIgnoreCase(Long productId, String size, String colour);
    boolean existsByProductIdAndSizeIgnoreCaseAndColourIgnoreCaseAndIdNot(Long productId, String size, String colour, Long id);
    boolean existsByProductIdAndSizeSystemAndSizeValueAndColourIgnoreCase(Long productId, SizeSystem sizeSystem, BigDecimal sizeValue, String colour);
    boolean existsByProductIdAndSizeSystemAndSizeValueAndColourIgnoreCaseAndIdNot(Long productId, SizeSystem sizeSystem, BigDecimal sizeValue, String colour, Long id);

    @Query("select v from ProductVariant v join fetch v.product p join fetch p.category join fetch p.brand join fetch p.supplier where v.id=:id")
    Optional<ProductVariant> findDetailedById(@Param("id") Long id);
}
