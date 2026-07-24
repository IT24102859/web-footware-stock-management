package com.example.webfootware.repository;

import com.example.webfootware.entity.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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
}
