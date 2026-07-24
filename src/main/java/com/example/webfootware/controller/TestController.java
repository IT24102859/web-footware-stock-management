package com.example.webfootware.controller;

import com.example.webfootware.entity.Stock;
import com.example.webfootware.observer.StockManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.UUID;

@Controller
public class TestController {
    
    @Autowired
    private StockManager stockManager;
    
    @GetMapping("/test-observers")
    @ResponseBody
    public String testObservers() {
        System.out.println("🧪 TESTING OBSERVER SYSTEM...");
        System.out.println("🔍 DEBUG: StockManager is null: " + (stockManager == null));
        
        // Create a test stock item
        Stock testStock = new Stock();
        testStock.setItemId("TEST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        testStock.setItemName("Test Observer Item");
        testStock.setType(Stock.ItemType.FLIP_FLOPS);
        testStock.setGender(Stock.Gender.MEN);
        testStock.setQuantity(5); // Low stock
        testStock.setPrice(java.math.BigDecimal.valueOf(19.99));
        testStock.setLowStockThreshold(10);
        
        System.out.println("🔍 DEBUG: Created test stock: " + testStock.getItemName());
        
        // Test observer notifications
        if (stockManager != null) {
            System.out.println("🔍 DEBUG: Calling notifyStockAdded...");
            stockManager.notifyStockAdded(testStock);
            System.out.println("🔍 DEBUG: Calling notifyStockLow...");
            stockManager.notifyStockLow(testStock);
            System.out.println("🔍 DEBUG: Observer test completed");
            return "Observer test completed - check console for messages";
        } else {
            System.out.println("❌ ERROR: StockManager is null in test method!");
            return "ERROR: StockManager is null!";
        }
    }
}
