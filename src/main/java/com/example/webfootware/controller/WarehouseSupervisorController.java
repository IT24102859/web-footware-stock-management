package com.example.webfootware.controller;

import com.example.webfootware.entity.Stock;
import com.example.webfootware.observer.StockManager;
import com.example.webfootware.repository.StockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/warehouse-supervisor")
public class WarehouseSupervisorController {

    @Autowired
    private StockRepository stockRepository;
    
    @Autowired
    private StockManager stockManager;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Stock> allStocks = stockRepository.findAll();
        List<Stock> lowStocks = stockRepository.findLowStockItems();
        
        // Calculate total quantity
        int totalQuantity = allStocks.stream()
                .mapToInt(Stock::getQuantity)
                .sum();
        
        model.addAttribute("allStocks", allStocks);
        model.addAttribute("lowStocks", lowStocks);
        model.addAttribute("totalItems", allStocks.size());
        model.addAttribute("lowStockCount", lowStocks.size());
        model.addAttribute("totalQuantity", totalQuantity);
        
        return "warehouse-supervisor/dashboard";
    }

    @GetMapping("/stocks")
    public String stocks(Model model) {
        List<Stock> stocks = stockRepository.findAll();
        model.addAttribute("stocks", stocks);
        return "warehouse-supervisor/stocks";
    }

    @GetMapping("/stocks/add")
    public String addStockForm(Model model) {
        model.addAttribute("stock", new Stock());
        return "warehouse-supervisor/add-stock";
    }

    @PostMapping("/stocks/add")
    public String addStock(@ModelAttribute Stock stock, RedirectAttributes redirectAttributes) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🚀 REAL STOCK ADDITION STARTED");
        System.out.println("=".repeat(60));
        System.out.println("🔍 DEBUG: addStock method called!");
        System.out.println("🔍 DEBUG: StockManager is null: " + (stockManager == null));
        System.out.println("🔍 DEBUG: Stock object received: " + stock);
        
        try {
            // Generate unique item ID
            String itemId = "ITEM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            stock.setItemId(itemId);
            
            System.out.println("🔍 DEBUG: Generated item ID: " + itemId);
            System.out.println("🔍 DEBUG: Stock name: " + stock.getItemName());
            System.out.println("🔍 DEBUG: Stock quantity: " + stock.getQuantity());
            
            // Save stock to database
            Stock savedStock = stockRepository.save(stock);
            
            // Debug logging
            System.out.println("🔍 DEBUG: Stock saved to database: " + savedStock.getItemName());
            System.out.println("🔍 DEBUG: About to notify observers...");
            
            // Notify observers about stock addition
            if (stockManager != null) {
                System.out.println("🔍 DEBUG: StockManager is available, calling notifyStockAdded...");
                stockManager.notifyStockAdded(savedStock);
                System.out.println("🔍 DEBUG: notifyStockAdded completed");
            } else {
                System.out.println("❌ ERROR: StockManager is null!");
            }
            
            // Check if stock is low and notify
            if (savedStock.isLowStock()) {
                System.out.println("🔍 DEBUG: Stock is low, calling notifyStockLow...");
                if (stockManager != null) {
                    stockManager.notifyStockLow(savedStock);
                    System.out.println("🔍 DEBUG: notifyStockLow completed");
                }
            }
            
            redirectAttributes.addFlashAttribute("success", "Stock item added successfully");
            System.out.println("✅ REAL STOCK ADDITION COMPLETED SUCCESSFULLY");
            System.out.println("=".repeat(60) + "\n");
        } catch (Exception e) {
            System.out.println("❌ ERROR in addStock: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Error adding stock item: " + e.getMessage());
            System.out.println("❌ REAL STOCK ADDITION FAILED");
            System.out.println("=".repeat(60) + "\n");
        }
        return "redirect:/warehouse-supervisor/stocks";
    }

    @GetMapping("/stocks/edit/{id}")
    public String editStockForm(@PathVariable Long id, Model model) {
        Stock stock = stockRepository.findById(id).orElse(null);
        if (stock == null) {
            return "redirect:/warehouse-supervisor/stocks";
        }
        model.addAttribute("stock", stock);
        return "warehouse-supervisor/edit-stock";
    }

    @PostMapping("/stocks/update")
    public String updateStock(@ModelAttribute Stock stock, RedirectAttributes redirectAttributes) {
        try {
            Stock existingStock = stockRepository.findById(stock.getId()).orElse(null);
            if (existingStock != null) {
                // Store old stock for comparison
                Stock oldStock = new Stock();
                oldStock.setId(existingStock.getId());
                oldStock.setItemId(existingStock.getItemId());
                oldStock.setItemName(existingStock.getItemName());
                oldStock.setType(existingStock.getType());
                oldStock.setGender(existingStock.getGender());
                oldStock.setQuantity(existingStock.getQuantity());
                oldStock.setPrice(existingStock.getPrice());
                oldStock.setImagePath(existingStock.getImagePath());
                oldStock.setLowStockThreshold(existingStock.getLowStockThreshold());
                
                // Update stock properties
                existingStock.setItemName(stock.getItemName());
                existingStock.setType(stock.getType());
                existingStock.setGender(stock.getGender());
                existingStock.setQuantity(stock.getQuantity());
                existingStock.setPrice(stock.getPrice());
                existingStock.setImagePath(stock.getImagePath());
                existingStock.setLowStockThreshold(stock.getLowStockThreshold());
                
                // Save updated stock
                Stock updatedStock = stockRepository.save(existingStock);
                
                // Notify observers about stock update
                stockManager.notifyStockUpdated(oldStock, updatedStock);
                
                // Check if stock became low after update
                if (updatedStock.isLowStock()) {
                    stockManager.notifyStockLow(updatedStock);
                }
                
                redirectAttributes.addFlashAttribute("success", "Stock item updated successfully");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating stock item: " + e.getMessage());
        }
        return "redirect:/warehouse-supervisor/stocks";
    }

    @PostMapping("/stocks/delete/{id}")
    public String deleteStock(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            // Get stock before deletion for notification
            Stock stockToDelete = stockRepository.findById(id).orElse(null);
            
            if (stockToDelete != null) {
                // Delete stock from database
                stockRepository.deleteById(id);
                
                // Notify observers about stock deletion
                stockManager.notifyStockDeleted(stockToDelete);
                
                redirectAttributes.addFlashAttribute("success", "Stock item deleted successfully");
            } else {
                redirectAttributes.addFlashAttribute("error", "Stock item not found");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting stock item: " + e.getMessage());
        }
        return "redirect:/warehouse-supervisor/stocks";
    }

    @GetMapping("/low-stocks")
    public String lowStocks(Model model) {
        List<Stock> lowStocks = stockRepository.findLowStockItems();
        model.addAttribute("lowStocks", lowStocks);
        return "warehouse-supervisor/low-stocks";
    }
    
    @GetMapping("/test-observers")
    public String testObservers(RedirectAttributes redirectAttributes) {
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
        } else {
            System.out.println("❌ ERROR: StockManager is null in test method!");
        }
        
        redirectAttributes.addFlashAttribute("success", "Observer test completed - check console for messages");
        return "redirect:/warehouse-supervisor/stocks";
    }
}
