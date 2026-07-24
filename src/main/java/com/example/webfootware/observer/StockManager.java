package com.example.webfootware.observer;

import com.example.webfootware.entity.Stock;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Stock Manager that implements the Subject pattern
 * Manages stock operations and notifies observers
 */
@Component
public class StockManager implements StockSubject {
    
    private final List<StockObserver> observers = new ArrayList<>();
    
    @Override
    public void addObserver(StockObserver observer) {
        observers.add(observer);
        System.out.println("Observer added: " + observer.getClass().getSimpleName());
    }
    
    @Override
    public void removeObserver(StockObserver observer) {
        observers.remove(observer);
        System.out.println("Observer removed: " + observer.getClass().getSimpleName());
    }
    
    @Override
    public void notifyStockAdded(Stock stock) {
        System.out.println("🔔 Notifying " + observers.size() + " observers about stock addition");
        System.out.println("🔍 DEBUG: StockManager.notifyStockAdded called for: " + stock.getItemName());
        for (StockObserver observer : observers) {
            System.out.println("🔍 DEBUG: Calling observer: " + observer.getClass().getSimpleName());
            observer.onStockAdded(stock);
        }
    }
    
    @Override
    public void notifyStockUpdated(Stock oldStock, Stock newStock) {
        System.out.println("🔔 Notifying " + observers.size() + " observers about stock update");
        for (StockObserver observer : observers) {
            observer.onStockUpdated(oldStock, newStock);
        }
    }
    
    @Override
    public void notifyStockLow(Stock stock) {
        System.out.println("🔔 Notifying " + observers.size() + " observers about low stock");
        for (StockObserver observer : observers) {
            observer.onStockLow(stock);
        }
    }
    
    @Override
    public void notifyStockDeleted(Stock stock) {
        System.out.println("🔔 Notifying " + observers.size() + " observers about stock deletion");
        for (StockObserver observer : observers) {
            observer.onStockDeleted(stock);
        }
    }
}
