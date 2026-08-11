package com.example.webfootware.repository;

import com.example.webfootware.entity.Sales;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SalesRepository extends JpaRepository<Sales, Long> {
    long countByPromotionId(Long promotionId);
    List<Sales> findByPromotionIdOrderBySaleDateDesc(Long promotionId);
    Optional<Sales> findByInvoiceId(String invoiceId);
    Optional<Sales> findTopByInvoiceIdStartingWithOrderByInvoiceIdDesc(String prefix);
    List<Sales> findByCustomerIdOrderBySaleDateDesc(Long customerId);
    
    @Query("SELECT s FROM Sales s LEFT JOIN FETCH s.salesItems si LEFT JOIN FETCH si.stock LEFT JOIN FETCH s.promotion LEFT JOIN FETCH s.salesAssistant WHERE s.invoiceId = :invoiceId")
    Optional<Sales> findByInvoiceIdWithDetails(@Param("invoiceId") String invoiceId);

    @Query("SELECT DISTINCT s FROM Sales s LEFT JOIN FETCH s.salesItems si LEFT JOIN FETCH si.stock LEFT JOIN FETCH s.salesAssistant WHERE LOWER(s.invoiceId) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.customerName) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(COALESCE(s.customerPhone, '')) LIKE LOWER(CONCAT('%', :search, '%')) ORDER BY s.saleDate DESC")
    List<Sales> searchSalesWithDetails(@Param("search") String search);

    @Query("SELECT DISTINCT s FROM Sales s LEFT JOIN FETCH s.salesItems si LEFT JOIN FETCH si.stock LEFT JOIN FETCH s.salesAssistant ORDER BY s.saleDate DESC")
    List<Sales> findAllWithDetailsOrderBySaleDateDesc();
    
    @Query("SELECT s FROM Sales s WHERE s.saleDate BETWEEN :startDate AND :endDate")
    List<Sales> findBySaleDateBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT SUM(s.finalAmount) FROM Sales s WHERE s.saleDate BETWEEN :startDate AND :endDate")
    BigDecimal getTotalRevenueByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT COUNT(s) FROM Sales s WHERE s.saleDate BETWEEN :startDate AND :endDate")
    Long getTotalSalesCountByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COALESCE(SUM(si.quantity), 0) FROM Sales s JOIN s.salesItems si WHERE s.saleDate BETWEEN :startDate AND :endDate")
    Long getTotalItemsSoldByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}

