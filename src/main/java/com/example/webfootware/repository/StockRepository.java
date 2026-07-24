package com.example.webfootware.repository;

import com.example.webfootware.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findByItemId(String itemId);
    List<Stock> findByType(Stock.ItemType type);
    List<Stock> findByGender(Stock.Gender gender);
    List<Stock> findByTypeAndGender(Stock.ItemType type, Stock.Gender gender);
    
    @Query("SELECT s FROM Stock s WHERE s.quantity <= s.lowStockThreshold")
    List<Stock> findLowStockItems();
    
    @Query("SELECT s FROM Stock s WHERE s.itemName LIKE %?1% OR s.itemId LIKE %?1%")
    List<Stock> searchByItemNameOrId(String searchTerm);
    
    boolean existsByItemId(String itemId);
}

