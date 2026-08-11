package com.example.webfootware.repository;
import com.example.webfootware.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StockMovementRepository extends JpaRepository<StockMovement,Long> {
    List<StockMovement> findBySaleIdOrderByCreatedAtAsc(Long saleId);
}
