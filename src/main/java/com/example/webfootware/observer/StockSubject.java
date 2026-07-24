package com.example.webfootware.observer;

/**
 * Subject interface for stock events
 */
public interface StockSubject {
    void addObserver(StockObserver observer);
    void removeObserver(StockObserver observer);
    void notifyStockAdded(com.example.webfootware.entity.Stock stock);
    void notifyStockUpdated(com.example.webfootware.entity.Stock oldStock, com.example.webfootware.entity.Stock newStock);
    void notifyStockLow(com.example.webfootware.entity.Stock stock);
    void notifyStockDeleted(com.example.webfootware.entity.Stock stock);
}
