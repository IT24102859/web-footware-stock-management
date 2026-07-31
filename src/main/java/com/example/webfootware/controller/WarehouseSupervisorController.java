package com.example.webfootware.controller;

import com.example.webfootware.entity.Stock;
import com.example.webfootware.observer.StockManager;
import com.example.webfootware.repository.StockRepository;
import com.example.webfootware.service.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/warehouse-supervisor")
public class WarehouseSupervisorController {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private StockManager stockManager;

    @Autowired
    private StockService stockService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Stock> allStocks = stockRepository.findAll();
        List<Stock> lowStocks = stockRepository.findLowStockItems();
        int totalQuantity = allStocks.stream().mapToInt(stock -> stock.getQuantity() == null ? 0 : stock.getQuantity()).sum();

        model.addAttribute("allStocks", allStocks);
        model.addAttribute("lowStocks", lowStocks);
        model.addAttribute("totalItems", allStocks.size());
        model.addAttribute("lowStockCount", lowStocks.size());
        model.addAttribute("totalQuantity", totalQuantity);
        return "warehouse-supervisor/dashboard";
    }

    @GetMapping("/stocks")
    public String stocks(Model model) {
        model.addAttribute("stocks", stockRepository.findAll());
        return "warehouse-supervisor/stocks";
    }

    @GetMapping("/stocks/add")
    public String addStockForm(Model model) {
        model.addAttribute("stock", new Stock());
        return "warehouse-supervisor/add-stock";
    }

    @PostMapping("/stocks/add")
    public String addStock(@ModelAttribute Stock stock, RedirectAttributes redirectAttributes) {
        try {
            Stock savedStock = stockService.createStock(stock);
            if (stockManager != null) {
                stockManager.notifyStockAdded(savedStock);
                if (savedStock.isLowStock()) {
                    stockManager.notifyStockLow(savedStock);
                }
            }
            redirectAttributes.addFlashAttribute("success", "Stock item added successfully. Product ID: " + savedStock.getItemId());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error adding stock item: " + e.getMessage());
        }
        return "redirect:/warehouse-supervisor/stocks";
    }

    @GetMapping("/stocks/edit/{id}")
    public String editStockForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Stock stock = stockRepository.findById(id).orElse(null);
        if (stock == null) {
            redirectAttributes.addFlashAttribute("error", "Stock item not found");
            return "redirect:/warehouse-supervisor/stocks";
        }
        model.addAttribute("stock", stock);
        return "warehouse-supervisor/edit-stock";
    }

    @PostMapping("/stocks/update")
    public String updateStock(@ModelAttribute Stock stock, RedirectAttributes redirectAttributes) {
        try {
            Stock existingStock = stockRepository.findById(stock.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Stock item not found"));
            Stock oldStock = copyStock(existingStock);
            Stock updatedStock = stockService.updateExistingStock(stock);

            if (stockManager != null) {
                stockManager.notifyStockUpdated(oldStock, updatedStock);
                if (updatedStock.isLowStock()) {
                    stockManager.notifyStockLow(updatedStock);
                }
            }
            redirectAttributes.addFlashAttribute("success", "Stock item updated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating stock item: " + e.getMessage());
        }
        return "redirect:/warehouse-supervisor/stocks";
    }

    @PostMapping("/stocks/delete/{id}")
    public String deleteStock(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Stock stockToDelete = stockRepository.findById(id).orElse(null);
            if (stockToDelete == null) {
                redirectAttributes.addFlashAttribute("error", "Stock item not found");
                return "redirect:/warehouse-supervisor/stocks";
            }
            stockRepository.deleteById(id);
            if (stockManager != null) {
                stockManager.notifyStockDeleted(stockToDelete);
            }
            redirectAttributes.addFlashAttribute("success", "Stock item deleted successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting stock item: " + e.getMessage());
        }
        return "redirect:/warehouse-supervisor/stocks";
    }

    @GetMapping("/low-stocks")
    public String lowStocks(Model model) {
        model.addAttribute("lowStocks", stockRepository.findLowStockItems());
        return "warehouse-supervisor/low-stocks";
    }

    @GetMapping("/test-observers")
    public String testObservers(RedirectAttributes redirectAttributes) {
        Stock testStock = new Stock();
        testStock.setItemId("TEST-OBSERVER");
        testStock.setItemName("Test Observer Item");
        testStock.setType(Stock.ItemType.FLIP_FLOPS);
        testStock.setGender(Stock.Gender.MEN);
        testStock.setQuantity(5);
        testStock.setPrice(BigDecimal.valueOf(19.99));
        testStock.setLowStockThreshold(10);
        testStock.setReorderLevel(10);

        if (stockManager != null) {
            stockManager.notifyStockAdded(testStock);
            stockManager.notifyStockLow(testStock);
        }
        redirectAttributes.addFlashAttribute("success", "Observer test completed");
        return "redirect:/warehouse-supervisor/stocks";
    }

    @GetMapping("/api/stocks")
    @ResponseBody
    public List<Map<String, Object>> stocksApi(@RequestParam(required = false) String search) {
        return stockService.search(search).stream().map(stock -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", stock.getId());
            item.put("productId", stock.getItemId());
            item.put("sku", stock.getSku() == null ? "" : stock.getSku());
            item.put("barcode", stock.getBarcode() == null ? "" : stock.getBarcode());
            item.put("productName", stock.getItemName());
            item.put("category", stock.getType() == null ? "" : stock.getType().name());
            item.put("brand", stock.getBrand() == null ? "" : stock.getBrand());
            item.put("size", stock.getSize() == null ? "" : stock.getSize());
            item.put("colour", stock.getColour() == null ? "" : stock.getColour());
            item.put("costPrice", stock.getCostPrice() == null ? BigDecimal.ZERO : stock.getCostPrice());
            item.put("sellingPrice", stock.getEffectiveSellingPrice() == null ? BigDecimal.ZERO : stock.getEffectiveSellingPrice());
            item.put("availableQuantity", stock.getQuantity() == null ? 0 : stock.getQuantity());
            item.put("minimumStockLevel", stock.getLowStockThreshold() == null ? 0 : stock.getLowStockThreshold());
            item.put("reorderLevel", stock.getEffectiveReorderLevel());
            item.put("stockStatus", stock.getStockStatus());
            item.put("storageLocation", stock.getStorageLocation() == null ? "" : stock.getStorageLocation());
            item.put("productStatus", stock.getProductStatus() == null ? Stock.ProductStatus.ACTIVE.name() : stock.getProductStatus().name());
            item.put("lastUpdated", stock.getUpdatedAt() == null ? stock.getCreatedAt().toString() : stock.getUpdatedAt().toString());
            return item;
        }).collect(Collectors.toList());
    }

    private Stock copyStock(Stock stock) {
        Stock oldStock = new Stock();
        oldStock.setId(stock.getId());
        oldStock.setItemId(stock.getItemId());
        oldStock.setSku(stock.getSku());
        oldStock.setBarcode(stock.getBarcode());
        oldStock.setItemName(stock.getItemName());
        oldStock.setProductDescription(stock.getProductDescription());
        oldStock.setType(stock.getType());
        oldStock.setGender(stock.getGender());
        oldStock.setQuantity(stock.getQuantity());
        oldStock.setPrice(stock.getPrice());
        oldStock.setCostPrice(stock.getCostPrice());
        oldStock.setSellingPrice(stock.getSellingPrice());
        oldStock.setBrand(stock.getBrand());
        oldStock.setSize(stock.getSize());
        oldStock.setColour(stock.getColour());
        oldStock.setImagePath(stock.getImagePath());
        oldStock.setLowStockThreshold(stock.getLowStockThreshold());
        oldStock.setReorderLevel(stock.getReorderLevel());
        oldStock.setStorageLocation(stock.getStorageLocation());
        oldStock.setProductStatus(stock.getProductStatus());
        return oldStock;
    }
}
