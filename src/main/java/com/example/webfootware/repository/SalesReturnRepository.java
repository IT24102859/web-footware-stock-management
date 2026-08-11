package com.example.webfootware.repository;

import com.example.webfootware.entity.SalesReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SalesReturnRepository extends JpaRepository<SalesReturn, Long> {
    Optional<SalesReturn> findTopByReturnIdStartingWithOrderByReturnIdDesc(String prefix);
    @Query("select coalesce(sum(r.quantity),0) from SalesReturn r where r.salesItem.id=:salesItemId")
    long returnedQuantity(@Param("salesItemId") Long salesItemId);
    List<SalesReturn> findBySalesInvoiceIdContainingIgnoreCase(String invoiceId);

    @Query("SELECT r FROM SalesReturn r JOIN FETCH r.sales JOIN FETCH r.salesItem JOIN FETCH r.stock JOIN FETCH r.processedBy ORDER BY r.returnDate DESC")
    List<SalesReturn> findAllWithDetails();

    @Query("SELECT COUNT(r) FROM SalesReturn r WHERE r.returnDate BETWEEN :startDate AND :endDate")
    Long countByReturnDateBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}
