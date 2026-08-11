package com.example.webfootware.repository;

import com.example.webfootware.entity.Purchase;
import com.example.webfootware.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

@Repository
public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    Optional<Purchase> findByPurchaseId(String purchaseId);
    List<Purchase> findByStatus(Purchase.PurchaseStatus status);
    List<Purchase> findBySupplierOrderByPurchaseDateDesc(Supplier supplier);
    long countBySupplier(Supplier supplier);

    @Query("SELECT COALESCE(SUM(p.totalAmount), 0) FROM Purchase p WHERE p.supplier = :supplier")
    java.math.BigDecimal getTotalPurchasedBySupplier(@Param("supplier") Supplier supplier);

    @Query("SELECT COUNT(p) FROM Purchase p WHERE p.supplier = :supplier AND p.status = :status")
    Long countBySupplierAndStatus(@Param("supplier") Supplier supplier, @Param("status") Purchase.PurchaseStatus status);

    @Query("select distinct p from Purchase p left join fetch p.purchaseItems i left join fetch i.stock left join fetch i.productVariant where p.id=:id")
    Optional<Purchase> findDetailedById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select distinct p from Purchase p left join fetch p.purchaseItems i left join fetch i.stock left join fetch i.productVariant where p.id=:id")
    Optional<Purchase> findLockedDetailedById(@Param("id") Long id);

    Optional<Purchase> findTopByPurchaseIdStartingWithOrderByPurchaseIdDesc(String prefix);
}

