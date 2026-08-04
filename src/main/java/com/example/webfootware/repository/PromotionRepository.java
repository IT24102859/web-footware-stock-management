package com.example.webfootware.repository;

import com.example.webfootware.entity.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import com.example.webfootware.entity.PromotionStatus;

@Repository
public interface PromotionRepository extends JpaRepository<Promotion, Long> {
    Optional<Promotion> findByPromotionId(String promotionId);
    
    @Query("SELECT p FROM Promotion p WHERE p.active = true AND p.startDate <= :today AND p.endDate >= :today AND p.usedQuantity < p.maxQuantity")
    List<Promotion> findActivePromotions(@Param("today") LocalDate today);
    
    @Query("SELECT p FROM Promotion p WHERE p.active = true AND p.startDate <= :today AND p.endDate >= :today")
    List<Promotion> findActivePromotionsIgnoreUsage(@Param("today") LocalDate today);
    
    @Query("SELECT p FROM Promotion p WHERE p.active = true")
    List<Promotion> findAllActivePromotions();
    
    boolean existsByPromotionId(String promotionId);
    boolean existsByPromotionCodeIgnoreCase(String code);
    Optional<Promotion> findTopByPromotionCodeStartingWithOrderByPromotionCodeDesc(String prefix);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from Promotion p where p.id=:id")
    Optional<Promotion> findByIdForUpdate(@Param("id") Long id);
    @Query("select distinct p from Promotion p left join fetch p.applicableProducts left join fetch p.applicableCategories left join fetch p.applicableBrands where p.id=:id")
    Optional<Promotion> findDetailedById(@Param("id") Long id);
    @Query("select p from Promotion p where (:search is null or :search='' or lower(p.promotionName) like lower(concat('%',:search,'%')) or lower(coalesce(p.promotionCode,p.promotionId)) like lower(concat('%',:search,'%'))) and (:status is null or p.status=:status) and (:fromDate is null or p.endDateTime>=:fromDate) and (:toDate is null or p.startDateTime<=:toDate)")
    Page<Promotion> search(@Param("search") String search, @Param("status") PromotionStatus status, @Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate, Pageable pageable);
    long countByStatus(PromotionStatus status);
    @Query("select p from Promotion p where p.status=com.example.webfootware.entity.PromotionStatus.ACTIVE and p.startDateTime<=:now and p.endDateTime>:now and (p.usageLimit is null or p.currentUsage<p.usageLimit)")
    List<Promotion> findValid(@Param("now") LocalDateTime now);
}
