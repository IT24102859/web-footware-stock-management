package com.example.webfootware.controller;

import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/accountant")
public class AccountantController {

    @Autowired
    private SalesRepository salesRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private PurchaseRepository purchaseRepository;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // Get revenue for current month
        LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endOfMonth = LocalDateTime.now();
        
        BigDecimal monthlyRevenue = salesRepository.getTotalRevenueByDateRange(startOfMonth, endOfMonth);
        Long monthlySalesCount = salesRepository.getTotalSalesCountByDateRange(startOfMonth, endOfMonth);
        
        // Calculate total stock value
        List<Stock> allStocks = stockRepository.findAll();
        BigDecimal totalStockValue = allStocks.stream()
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        model.addAttribute("monthlyRevenue", monthlyRevenue != null ? monthlyRevenue : BigDecimal.ZERO);
        model.addAttribute("monthlySalesCount", monthlySalesCount != null ? monthlySalesCount : 0);
        model.addAttribute("totalStockValue", totalStockValue);
        model.addAttribute("totalItems", allStocks.size());
        
        return "accountant/dashboard";
    }

    @GetMapping("/reports/revenue")
    public String revenueReports(Model model,
                                @RequestParam(required = false) String startDate,
                                @RequestParam(required = false) String endDate) {
        LocalDateTime start;
        LocalDateTime end;
        
        if (startDate != null && endDate != null) {
            start = LocalDateTime.parse(startDate + "T00:00:00");
            end = LocalDateTime.parse(endDate + "T23:59:59");
        } else {
            // Default to current month
            start = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            end = LocalDateTime.now();
        }
        
        List<Sales> sales = salesRepository.findBySaleDateBetween(start, end);
        BigDecimal totalRevenue = salesRepository.getTotalRevenueByDateRange(start, end);
        Long totalSalesCount = salesRepository.getTotalSalesCountByDateRange(start, end);
        
        model.addAttribute("sales", sales);
        model.addAttribute("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        model.addAttribute("totalSalesCount", totalSalesCount != null ? totalSalesCount : 0);
        model.addAttribute("startDate", start.toLocalDate().toString());
        model.addAttribute("endDate", end.toLocalDate().toString());
        
        return "accountant/revenue-reports";
    }

    @GetMapping("/reports/stock-value")
    public String stockValueReports(Model model) {
        List<Stock> allStocks = stockRepository.findAll();
        BigDecimal totalStockValue = allStocks.stream()
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Calculate value by type
        BigDecimal flipFlopsValue = allStocks.stream()
                .filter(stock -> stock.getType() == Stock.ItemType.FLIP_FLOPS)
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal slippersValue = allStocks.stream()
                .filter(stock -> stock.getType() == Stock.ItemType.SLIPPERS)
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal shoesValue = allStocks.stream()
                .filter(stock -> stock.getType() == Stock.ItemType.SHOES)
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal sandalsValue = allStocks.stream()
                .filter(stock -> stock.getType() == Stock.ItemType.SANDALS)
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        model.addAttribute("allStocks", allStocks);
        model.addAttribute("totalStockValue", totalStockValue);
        model.addAttribute("flipFlopsValue", flipFlopsValue);
        model.addAttribute("slippersValue", slippersValue);
        model.addAttribute("shoesValue", shoesValue);
        model.addAttribute("sandalsValue", sandalsValue);
        
        return "accountant/stock-value-reports";
    }

    @GetMapping("/reports/purchases")
    public String purchaseReports(Model model,
                                 @RequestParam(required = false) String startDate,
                                 @RequestParam(required = false) String endDate) {
        LocalDateTime start;
        LocalDateTime end;
        
        if (startDate != null && endDate != null) {
            start = LocalDateTime.parse(startDate + "T00:00:00");
            end = LocalDateTime.parse(endDate + "T23:59:59");
        } else {
            // Default to current month
            start = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            end = LocalDateTime.now();
        }
        
        List<Purchase> purchases = purchaseRepository.findAll();
        BigDecimal totalPurchaseValue = purchases.stream()
                .map(Purchase::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        model.addAttribute("purchases", purchases);
        model.addAttribute("totalPurchaseValue", totalPurchaseValue);
        model.addAttribute("startDate", start.toLocalDate().toString());
        model.addAttribute("endDate", end.toLocalDate().toString());
        
        return "accountant/purchase-reports";
    }

    @GetMapping("/sales")
    public String salesRecords(Model model,
                              @RequestParam(required = false) String startDate,
                              @RequestParam(required = false) String endDate) {
        LocalDateTime start;
        LocalDateTime end;
        
        if (startDate != null && endDate != null) {
            start = LocalDateTime.parse(startDate + "T00:00:00");
            end = LocalDateTime.parse(endDate + "T23:59:59");
        } else {
            // Default to current month
            start = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            end = LocalDateTime.now();
        }
        
        List<Sales> sales = salesRepository.findBySaleDateBetween(start, end);
        BigDecimal totalRevenue = salesRepository.getTotalRevenueByDateRange(start, end);
        Long totalSalesCount = salesRepository.getTotalSalesCountByDateRange(start, end);
        
        model.addAttribute("sales", sales);
        model.addAttribute("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        model.addAttribute("totalSalesCount", totalSalesCount != null ? totalSalesCount : 0);
        model.addAttribute("startDate", start.toLocalDate().toString());
        model.addAttribute("endDate", end.toLocalDate().toString());
        
        return "accountant/sales-records";
    }

    @GetMapping("/costs")
    public String costManagement(Model model) {
        List<Stock> allStocks = stockRepository.findAll();
        BigDecimal totalStockValue = allStocks.stream()
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        model.addAttribute("stocks", allStocks);
        model.addAttribute("totalStockValue", totalStockValue);
        
        return "accountant/cost-management";
    }

    @PostMapping("/costs/update")
    public String updateCost(@RequestParam Long stockId,
                           @RequestParam BigDecimal newPrice,
                           RedirectAttributes redirectAttributes) {
        try {
            Stock stock = stockRepository.findById(stockId).orElse(null);
            if (stock != null) {
                stock.setPrice(newPrice);
                stockRepository.save(stock);
                redirectAttributes.addFlashAttribute("success", "Item cost updated successfully");
            } else {
                redirectAttributes.addFlashAttribute("error", "Stock item not found");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating cost: " + e.getMessage());
        }
        return "redirect:/accountant/costs";
    }

    @GetMapping("/export")
    public String exportReports(Model model) {
        // This would handle export functionality
        return "accountant/export-reports";
    }
}
