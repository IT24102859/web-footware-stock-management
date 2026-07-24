package com.example.webfootware.observer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * Configuration class to register observers with the stock manager
 */
@Configuration
public class StockObserverConfig {
    
    @Autowired
    private StockManager stockManager;
    
    @Autowired
    private ConsoleStockLogger consoleLogger;
    
    @Autowired
    private LowStockAlertObserver lowStockAlert;
    
    @PostConstruct
    public void registerObservers() {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("INITIALIZING STOCK OBSERVER SYSTEM");
        System.out.println("=".repeat(50));
        
        // Register observers
        stockManager.addObserver(consoleLogger);
        stockManager.addObserver(lowStockAlert);
        
        System.out.println("Stock Observer System Initialized Successfully!");
        System.out.println("Observers registered:");
        System.out.println("   - ConsoleStockLogger");
        System.out.println("   - LowStockAlertObserver");
        System.out.println("=".repeat(50) + "\n");
    }
}
