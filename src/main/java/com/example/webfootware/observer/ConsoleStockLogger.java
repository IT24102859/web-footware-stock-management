package com.example.webfootware.observer;

import com.example.webfootware.entity.Stock;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Console Logger Observer that prints stock events to console
 */
@Component
public class ConsoleStockLogger implements StockObserver {
    
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @Override
    public void onStockAdded(Stock stock) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        System.out.println("\n" + "=".repeat(60));
        System.out.println(" STOCK ADDED - " + timestamp);
        System.out.println("=".repeat(60));
        System.out.println("Item ID: " + stock.getItemId());
        System.out.println("Name: " + stock.getItemName());
        System.out.println("️Type: " + stock.getType());
        System.out.println("Gender: " + stock.getGender());
        System.out.println("Quantity: " + stock.getQuantity());
        System.out.println("Price: $" + stock.getPrice());
        System.out.println("Low Stock Threshold: " + stock.getLowStockThreshold());
        System.out.println("=".repeat(60) + "\n");
    }
    
    @Override
    public void onStockUpdated(Stock oldStock, Stock newStock) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        System.out.println("\n" + "=".repeat(60));
        System.out.println("STOCK UPDATED - " + timestamp);
        System.out.println("=".repeat(60));
        System.out.println("Item ID: " + newStock.getItemId());
        System.out.println("Name: " + newStock.getItemName());
        
        // Show quantity changes
        if (!oldStock.getQuantity().equals(newStock.getQuantity())) {
            int quantityChange = newStock.getQuantity() - oldStock.getQuantity();
            String changeIndicator = quantityChange > 0 ? "📈" : "📉";
            System.out.println("Quantity: " + oldStock.getQuantity() + " → " + newStock.getQuantity() +
                             " (" + changeIndicator + " " + (quantityChange > 0 ? "+" : "") + quantityChange + ")");
        }
        
        // Show price changes
        if (!oldStock.getPrice().equals(newStock.getPrice())) {
            System.out.println("Price: $" + oldStock.getPrice() + " → $" + newStock.getPrice());
        }
        
        // Check if stock became low
        if (!oldStock.isLowStock() && newStock.isLowStock()) {
            System.out.println("WARNING: Stock is now LOW!");
        }
        
        System.out.println("=".repeat(60) + "\n");
    }
    
    @Override
    public void onStockLow(Stock stock) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🚨 LOW STOCK ALERT - " + timestamp);
        System.out.println("=".repeat(60));
        System.out.println("📦 Item ID: " + stock.getItemId());
        System.out.println("📝 Name: " + stock.getItemName());
        System.out.println("📊 Current Quantity: " + stock.getQuantity());
        System.out.println("⚠️  Low Stock Threshold: " + stock.getLowStockThreshold());
        System.out.println("🔴 Status: CRITICAL - RESTOCK NEEDED!");
        System.out.println("=".repeat(60) + "\n");
    }
    
    @Override
    public void onStockDeleted(Stock stock) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🗑️  STOCK DELETED - " + timestamp);
        System.out.println("=".repeat(60));
        System.out.println("📦 Item ID: " + stock.getItemId());
        System.out.println("📝 Name: " + stock.getItemName());
        System.out.println("🏷️  Type: " + stock.getType());
        System.out.println("👤 Gender: " + stock.getGender());
        System.out.println("=".repeat(60) + "\n");
    }
}
