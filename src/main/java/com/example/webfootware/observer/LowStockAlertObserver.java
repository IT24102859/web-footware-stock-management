package com.example.webfootware.observer;

import com.example.webfootware.entity.Stock;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Low Stock Alert Observer that monitors stock levels
 */
@Component
public class LowStockAlertObserver implements StockObserver {
    
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @Override
    public void onStockAdded(Stock stock) {
        // Check if newly added stock is already low
        if (stock.isLowStock()) {
            System.out.println("\n🚨 IMMEDIATE LOW STOCK ALERT FOR NEW ITEM!");
            onStockLow(stock);
        }
    }
    
    @Override
    public void onStockUpdated(Stock oldStock, Stock newStock) {
        // Check if stock became low after update
        if (!oldStock.isLowStock() && newStock.isLowStock()) {
            System.out.println("\n🚨 STOCK BECAME LOW AFTER UPDATE!");
            onStockLow(newStock);
        }
        
        // Check if stock is still low but quantity changed
        if (newStock.isLowStock() && !oldStock.getQuantity().equals(newStock.getQuantity())) {
            System.out.println("\n⚠️  LOW STOCK QUANTITY CHANGED!");
            onStockLow(newStock);
        }
    }
    
    @Override
    public void onStockLow(Stock stock) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        System.out.println("\n" + "🚨".repeat(20));
        System.out.println("🚨 LOW STOCK ALERT SYSTEM 🚨");
        System.out.println("🚨".repeat(20));
        System.out.println("⏰ Time: " + timestamp);
        System.out.println("📦 Item: " + stock.getItemName() + " (" + stock.getItemId() + ")");
        System.out.println("📊 Current Stock: " + stock.getQuantity());
        System.out.println("⚠️  Threshold: " + stock.getLowStockThreshold());
        System.out.println("🔴 Status: " + getStockStatus(stock));
        System.out.println("💡 Action Required: RESTOCK IMMEDIATELY!");
        System.out.println("🚨".repeat(20) + "\n");
    }
    
    @Override
    public void onStockDeleted(Stock stock) {
        // No special action needed for deleted stock
        System.out.println("ℹ️  Stock deleted: " + stock.getItemName() + " - No low stock monitoring needed");
    }
    
    private String getStockStatus(Stock stock) {
        if (stock.getQuantity() == 0) {
            return "OUT OF STOCK";
        } else if (stock.getQuantity() <= stock.getLowStockThreshold() / 2) {
            return "CRITICAL";
        } else {
            return "LOW";
        }
    }
}
