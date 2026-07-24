package com.example.webfootware.observer;

import com.example.webfootware.entity.Stock;

/**
 * Observer interface for stock events
 */
public interface StockObserver {
    void onStockAdded(Stock stock);
    void onStockUpdated(Stock oldStock, Stock newStock);
    void onStockLow(Stock stock);
    void onStockDeleted(Stock stock);
}
