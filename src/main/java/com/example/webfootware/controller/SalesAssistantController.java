package com.example.webfootware.controller;

import com.example.webfootware.entity.*;
import com.example.webfootware.observer.StockManager;
import com.example.webfootware.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/sales-assistant")
public class SalesAssistantController {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private SalesRepository salesRepository;

    @Autowired
    private PromotionRepository promotionRepository;

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private StockManager stockManager;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        try {
            List<Stock> availableStocks = stockRepository.findAll();
            LocalDate today = LocalDate.now();
            
            // Get all promotions first to debug
            List<Promotion> allPromotions = promotionRepository.findAll();
            System.out.println("Sales Dashboard - Total promotions in database: " + allPromotions.size());
            
            // Try multiple methods to get active promotions
            List<Promotion> activePromotions = promotionRepository.findActivePromotions(today);
            List<Promotion> activePromotionsIgnoreUsage = promotionRepository.findActivePromotionsIgnoreUsage(today);
            
            // Use the method that returns the most results
            List<Promotion> finalPromotions = activePromotions;
            if (activePromotionsIgnoreUsage.size() > activePromotions.size()) {
                finalPromotions = activePromotionsIgnoreUsage;
            }
            
            // If still no promotions, show all promotions for debugging
            if (finalPromotions.isEmpty() && !allPromotions.isEmpty()) {
                System.out.println("Sales Dashboard - No active promotions found, showing all promotions for debugging");
                finalPromotions = allPromotions;
            }
            
            System.out.println("Sales Dashboard - Found " + finalPromotions.size() + " active promotions");
            
            model.addAttribute("availableStocks", availableStocks);
            model.addAttribute("activePromotions", finalPromotions);
            return "sales-assistant/dashboard";
        } catch (Exception e) {
            System.out.println("Error loading dashboard: " + e.getMessage());
            model.addAttribute("availableStocks", new java.util.ArrayList<>());
            model.addAttribute("activePromotions", new java.util.ArrayList<>());
            return "sales-assistant/dashboard";
        }
    }

    @GetMapping("/stocks")
    public String stocks(Model model, @RequestParam(required = false) String search) {
        List<Stock> stocks;
        if (search != null && !search.trim().isEmpty()) {
            stocks = stockRepository.searchByItemNameOrId(search);
        } else {
            stocks = stockRepository.findAll();
        }
        model.addAttribute("stocks", stocks);
        model.addAttribute("search", search);
        return "sales-assistant/stocks";
    }

    @GetMapping("/sales/process")
    public String processSalesForm(Model model) {
        try {
            List<Stock> availableStocks = stockRepository.findAll();
            LocalDate today = LocalDate.now();
            
            System.out.println("Available stocks: " + availableStocks.size());
            System.out.println("Looking for active promotions on: " + today);
            
            // Get all promotions first to debug
            List<Promotion> allPromotions = promotionRepository.findAll();
            System.out.println("Total promotions in database: " + allPromotions.size());
            
            for (Promotion p : allPromotions) {
                System.out.println("Promotion: " + p.getPromotionName() + 
                    " | Active: " + p.isActive() + 
                    " | Start: " + p.getStartDate() + 
                    " | End: " + p.getEndDate() + 
                    " | Currently Active: " + p.isCurrentlyActive());
            }
            
            // Try multiple methods to get active promotions
            List<Promotion> activePromotions = promotionRepository.findActivePromotions(today);
            System.out.println("Found " + activePromotions.size() + " active promotions (with usage limit)");
            
            List<Promotion> activePromotionsIgnoreUsage = promotionRepository.findActivePromotionsIgnoreUsage(today);
            System.out.println("Found " + activePromotionsIgnoreUsage.size() + " active promotions (ignoring usage)");
            
            List<Promotion> allActivePromotions = promotionRepository.findAllActivePromotions();
            System.out.println("Found " + allActivePromotions.size() + " all active promotions");
            
            // Use the method that returns the most results
            List<Promotion> finalPromotions = activePromotions;
            if (activePromotionsIgnoreUsage.size() > activePromotions.size()) {
                finalPromotions = activePromotionsIgnoreUsage;
                System.out.println("Using promotions that ignore usage limit");
            }
            
            model.addAttribute("availableStocks", availableStocks);
            model.addAttribute("activePromotions", finalPromotions);
            model.addAttribute("sales", new Sales());
            return "sales-assistant/process-sales";
        } catch (Exception e) {
            System.out.println("Error loading sales process form: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("availableStocks", new java.util.ArrayList<>());
            model.addAttribute("activePromotions", new java.util.ArrayList<>());
            model.addAttribute("sales", new Sales());
            return "sales-assistant/process-sales";
        }
    }

    @PostMapping("/sales/process")
    public String processSales(@RequestParam String stockIds,
                              @RequestParam String quantities,
                              @RequestParam(required = false) Long promotionId,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {
        try {
            User salesAssistant = (User) authentication.getPrincipal();
            
            System.out.println("Received promotionId: " + promotionId);
            System.out.println("Stock IDs: " + stockIds);
            System.out.println("Quantities: " + quantities);
            
            // Parse stock IDs and quantities
            String[] stockIdArray = stockIds.split(",");
            String[] quantityArray = quantities.split(",");
            
            if (stockIdArray.length != quantityArray.length) {
                redirectAttributes.addFlashAttribute("error", "Invalid data provided");
                return "redirect:/sales-assistant/sales/process";
            }
            
            // Create new sales record
            Sales sales = new Sales();
            sales.setSalesAssistant(salesAssistant);
            sales.setSaleDate(LocalDateTime.now());
            
            // Generate invoice ID
            String invoiceId = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            sales.setInvoiceId(invoiceId);
            
            // Calculate total amount
            BigDecimal totalAmount = BigDecimal.ZERO;
            List<SalesItem> salesItems = new ArrayList<>();
            
            for (int i = 0; i < stockIdArray.length; i++) {
                Long stockId = Long.parseLong(stockIdArray[i]);
                Integer quantity = Integer.parseInt(quantityArray[i]);
                
                if (quantity > 0) {
                    Stock stock = stockRepository.findById(stockId).orElse(null);
                    if (stock == null) {
                        redirectAttributes.addFlashAttribute("error", "Product not found: " + stockId);
                        return "redirect:/sales-assistant/sales/process";
                    }
                    
                    if (stock.getQuantity() <= 0) {
                        redirectAttributes.addFlashAttribute("error", "Product '" + stock.getItemName() + "' is out of stock!");
                        return "redirect:/sales-assistant/sales/process";
                    }
                    
                    if (stock.getQuantity() < quantity) {
                        redirectAttributes.addFlashAttribute("error", "Insufficient stock for '" + stock.getItemName() + "'. Available: " + stock.getQuantity() + ", Requested: " + quantity);
                        return "redirect:/sales-assistant/sales/process";
                    }
                    
                    SalesItem salesItem = new SalesItem();
                    salesItem.setSales(sales);
                    salesItem.setStock(stock);
                    salesItem.setQuantity(quantity);
                    salesItem.setUnitPrice(stock.getPrice());
                    salesItem.setTotalPrice(stock.getPrice().multiply(BigDecimal.valueOf(quantity)));
                    
                    salesItems.add(salesItem);
                    totalAmount = totalAmount.add(salesItem.getTotalPrice());
                    
                    // Store old stock for comparison
                    Stock oldStock = new Stock();
                    oldStock.setId(stock.getId());
                    oldStock.setItemId(stock.getItemId());
                    oldStock.setItemName(stock.getItemName());
                    oldStock.setType(stock.getType());
                    oldStock.setGender(stock.getGender());
                    oldStock.setQuantity(stock.getQuantity());
                    oldStock.setPrice(stock.getPrice());
                    oldStock.setImagePath(stock.getImagePath());
                    oldStock.setLowStockThreshold(stock.getLowStockThreshold());
                    
                    // Update stock quantity
                    stock.setQuantity(stock.getQuantity() - quantity);
                    Stock updatedStock = stockRepository.save(stock);
                    
                    // Notify observers about stock update
                    stockManager.notifyStockUpdated(oldStock, updatedStock);
                    
                    // Check if stock became low after sale
                    if (updatedStock.isLowStock()) {
                        stockManager.notifyStockLow(updatedStock);
                    }
                }
            }
            
            // Apply promotion if selected
            BigDecimal discountAmount = BigDecimal.ZERO;
            System.out.println("Processing promotion ID: " + promotionId);
            
            if (promotionId != null && !promotionId.toString().trim().isEmpty()) {
                Promotion promotion = promotionRepository.findById(promotionId).orElse(null);
                System.out.println("Found promotion: " + (promotion != null ? promotion.getPromotionName() : "null"));
                
                if (promotion != null) {
                    System.out.println("Promotion details - Name: " + promotion.getPromotionName() + 
                        ", Active: " + promotion.isActive() + 
                        ", Currently Active: " + promotion.isCurrentlyActive() + 
                        ", Discount: " + promotion.getDiscountPercentage() + "%");
                    
                    if (promotion.isCurrentlyActive()) {
                        discountAmount = totalAmount.multiply(promotion.getDiscountPercentage().divide(BigDecimal.valueOf(100)));
                        sales.setPromotion(promotion);
                        System.out.println("Applied promotion: " + promotion.getPromotionName() + 
                            " with " + promotion.getDiscountPercentage() + "% discount. Discount amount: " + discountAmount);
                    } else {
                        System.out.println("Promotion is not currently active: " + promotion.getPromotionName());
                    }
                } else {
                    System.out.println("Promotion not found with ID: " + promotionId);
                }
            } else {
                System.out.println("No promotion selected");
            }
            
            // Check if there are any valid sales items
            if (salesItems.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "No valid items to process. Please check stock availability.");
                return "redirect:/sales-assistant/sales/process";
            }
            
            sales.setSalesItems(salesItems);
            sales.setTotalAmount(totalAmount);
            sales.setDiscountAmount(discountAmount);
            sales.setFinalAmount(totalAmount.subtract(discountAmount));
            
            salesRepository.save(sales);
            redirectAttributes.addFlashAttribute("success", "Sales processed successfully. Invoice ID: " + invoiceId);
            
            return "redirect:/sales-assistant/sales/invoice/" + invoiceId;
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error processing sales: " + e.getMessage());
            return "redirect:/sales-assistant/sales/process";
        }
    }

    @GetMapping("/sales/invoice/{invoiceId}")
    public String viewInvoice(@PathVariable String invoiceId, Model model) {
        System.out.println("Attempting to find invoice with ID: " + invoiceId);
        try {
            // First try with the new method that fetches all details
            Sales sales = salesRepository.findByInvoiceIdWithDetails(invoiceId).orElse(null);
            
            // If not found, try the basic method
            if (sales == null) {
                System.out.println("Invoice not found with details, trying basic query...");
                sales = salesRepository.findByInvoiceId(invoiceId).orElse(null);
            }
            
            if (sales == null) {
                System.out.println("Invoice not found: " + invoiceId);
                model.addAttribute("error", "Invoice not found: " + invoiceId);
                return "redirect:/sales-assistant/dashboard";
            }
            
            System.out.println("Found invoice: " + sales.getInvoiceId() + " with " + (sales.getSalesItems() != null ? sales.getSalesItems().size() : 0) + " items");
            
            if (sales.getPromotion() != null) {
                System.out.println("Promotion applied: " + sales.getPromotion().getPromotionName());
            } else {
                System.out.println("No promotion applied");
            }
            
            model.addAttribute("sales", sales);
            return "sales-assistant/invoice";
        } catch (Exception e) {
            System.out.println("Error loading invoice: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("error", "Error loading invoice: " + e.getMessage());
            return "redirect:/sales-assistant/dashboard";
        }
    }

    @GetMapping("/promotions")
    public String promotions(Model model) {
        try {
            LocalDate today = LocalDate.now();
            System.out.println("Looking for active promotions on: " + today);
            
            // Get all promotions first to debug
            List<Promotion> allPromotions = promotionRepository.findAll();
            System.out.println("Total promotions in database: " + allPromotions.size());
            
            for (Promotion p : allPromotions) {
                System.out.println("Promotion: " + p.getPromotionName() + 
                    " | Active: " + p.isActive() + 
                    " | Start: " + p.getStartDate() + 
                    " | End: " + p.getEndDate() + 
                    " | Currently Active: " + p.isCurrentlyActive());
            }
            
            List<Promotion> activePromotions = promotionRepository.findActivePromotions(today);
            System.out.println("Found " + activePromotions.size() + " active promotions");
            
            // Also try the alternative methods
            List<Promotion> allActivePromotions = promotionRepository.findAllActivePromotions();
            System.out.println("Found " + allActivePromotions.size() + " all active promotions");
            
            List<Promotion> activePromotionsIgnoreUsage = promotionRepository.findActivePromotionsIgnoreUsage(today);
            System.out.println("Found " + activePromotionsIgnoreUsage.size() + " active promotions (ignoring usage)");
            
            // Use the method that returns the most results
            List<Promotion> finalPromotions = activePromotions;
            if (activePromotionsIgnoreUsage.size() > activePromotions.size()) {
                finalPromotions = activePromotionsIgnoreUsage;
                System.out.println("Using promotions that ignore usage limit");
            }
            
            model.addAttribute("promotions", finalPromotions);
            return "sales-assistant/promotions";
        } catch (Exception e) {
            System.out.println("Error loading promotions: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("promotions", new java.util.ArrayList<>());
            return "sales-assistant/promotions";
        }
    }
    
    @GetMapping("/promotions/debug")
    public String debugPromotions(Model model) {
        try {
            List<Promotion> allPromotions = promotionRepository.findAll();
            model.addAttribute("allPromotions", allPromotions);
            return "sales-assistant/debug-promotions";
        } catch (Exception e) {
            System.out.println("Error loading debug promotions: " + e.getMessage());
            model.addAttribute("allPromotions", new java.util.ArrayList<>());
            return "sales-assistant/debug-promotions";
        }
    }
}
