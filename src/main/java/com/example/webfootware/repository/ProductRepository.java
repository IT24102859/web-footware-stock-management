package com.example.webfootware.repository;

import com.example.webfootware.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    boolean existsByProductCodeIgnoreCase(String code);
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);
    boolean existsByBarcodeIgnoreCase(String barcode);
    boolean existsByBarcodeIgnoreCaseAndIdNot(String barcode, Long id);
    Optional<Product> findTopByProductCodeStartingWithOrderByProductCodeDesc(String prefix);
    long countByDeletedFalse();
    long countByStatusAndDeletedFalse(ProductStatus status);

    @Query("select p from Product p join fetch p.category join fetch p.brand join fetch p.supplier " +
            "where p.id = :id and p.deleted = false")
    Optional<Product> findVisibleById(@Param("id") Long id);

    @Query("select p from Product p where p.deleted = false " +
            "and (:search is null or :search = '' or lower(p.productName) like lower(concat('%',:search,'%')) " +
            "or lower(p.productCode) like lower(concat('%',:search,'%')) or lower(p.sku) like lower(concat('%',:search,'%')) " +
            "or lower(coalesce(p.barcode,'')) like lower(concat('%',:search,'%'))) " +
            "and (:categoryId is null or p.category.id = :categoryId) and (:brandId is null or p.brand.id = :brandId) " +
            "and (:supplierId is null or p.supplier.id = :supplierId) and (:gender is null or p.gender = :gender) " +
            "and (:footwearType is null or p.footwearType = :footwearType) and (:status is null or p.status = :status)")
    Page<Product> search(@Param("search") String search, @Param("categoryId") Long categoryId,
                         @Param("brandId") Long brandId, @Param("supplierId") Long supplierId,
                         @Param("gender") Gender gender, @Param("footwearType") FootwearType footwearType,
                         @Param("status") ProductStatus status, Pageable pageable);
}
