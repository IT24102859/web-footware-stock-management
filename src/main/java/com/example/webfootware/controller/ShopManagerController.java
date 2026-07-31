package com.example.webfootware.controller;

import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import com.example.webfootware.service.SupplierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequestMapping("/shop-manager")
public class ShopManagerController {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PurchaseRepository purchaseRepository;

    @Autowired
    private SupplierService supplierService;


    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Stock> allStocks = stockRepository.findAll();
        List<Stock> lowStocks = stockRepository.findLowStockItems();
        List<Supplier> suppliers = supplierRepository.findByActiveTrue();
        
        // Calculate total stock value
        BigDecimal totalStockValue = allStocks.stream()
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        model.addAttribute("allStocks", allStocks);
        model.addAttribute("lowStocks", lowStocks);
        model.addAttribute("suppliers", suppliers);
        model.addAttribute("totalItems", allStocks.size());
        model.addAttribute("lowStockCount", lowStocks.size());
        model.addAttribute("supplierCount", suppliers.size());
        model.addAttribute("totalStockValue", totalStockValue);
        
        return "shop-manager/dashboard";
    }

    @GetMapping("/stocks")
    public String stocks(Model model) {
        List<Stock> stocks = stockRepository.findAll();
        
        // Calculate counts
        long wellStockedCount = stocks.stream().filter(stock -> stock.getQuantity() > 10).count();
        long lowStockCount = stocks.stream().filter(Stock::isLowStock).count();
        long outOfStockCount = stocks.stream().filter(stock -> stock.getQuantity() == 0).count();
        
        model.addAttribute("stocks", stocks);
        model.addAttribute("wellStockedCount", wellStockedCount);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("outOfStockCount", outOfStockCount);
        
        return "shop-manager/stocks";
    }

    @GetMapping("/low-stocks")
    public String lowStocks(Model model) {
        List<Stock> lowStocks = stockRepository.findLowStockItems();
        
        // Calculate counts and values
        long lowStockCount = lowStocks.stream().filter(Stock::isLowStock).count();
        long outOfStockCount = lowStocks.stream().filter(stock -> stock.getQuantity() == 0).count();
        BigDecimal totalValue = lowStocks.stream()
                .map(stock -> stock.getPrice().multiply(BigDecimal.valueOf(stock.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        model.addAttribute("lowStocks", lowStocks);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("outOfStockCount", outOfStockCount);
        model.addAttribute("totalValue", totalValue);
        
        return "shop-manager/low-stocks";
    }

    @GetMapping("/suppliers")
    public String suppliers(Model model,
                            @RequestParam(required = false) String search,
                            @RequestParam(required = false) SupplierStatus status,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "9") int size,
                            @RequestParam(defaultValue = "businessName") String sort,
                            @RequestParam(defaultValue = "asc") String direction) {
        Sort.Direction sortDirection = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));
        Page<Supplier> supplierPage = supplierService.findSuppliersPage(search, status, pageable);
        List<Supplier> suppliers = supplierPage.getContent();
        
        // Calculate counts
        long activeSupplierCount = suppliers.stream().filter(Supplier::isActive).count();
        long inactiveSupplierCount = suppliers.stream().filter(supplier -> !supplier.isActive()).count();
        
        model.addAttribute("suppliers", suppliers);
        model.addAttribute("activeSupplierCount", activeSupplierCount);
        model.addAttribute("inactiveSupplierCount", inactiveSupplierCount);
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("supplierPage", supplierPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        model.addAttribute("statuses", SupplierStatus.values());
        
        return "shop-manager/suppliers";
    }

    @GetMapping("/suppliers/add")
    public String addSupplierForm(Model model) {
        model.addAttribute("supplier", new Supplier());
        return "shop-manager/add-supplier";
    }

    @PostMapping("/suppliers/add")
    public String addSupplier(@ModelAttribute Supplier supplier, RedirectAttributes redirectAttributes) {
        try {
            Supplier savedSupplier = supplierService.createSupplier(supplier);
            redirectAttributes.addFlashAttribute("success", "Supplier added successfully. Supplier ID: " + savedSupplier.getSupplierId());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error adding supplier: " + e.getMessage());
        }
        return "redirect:/shop-manager/suppliers";
    }

    @GetMapping("/suppliers/edit/{id}")
    public String editSupplierForm(@PathVariable Long id, Model model) {
        Supplier supplier = supplierRepository.findById(id).orElse(null);
        if (supplier == null) {
            return "redirect:/shop-manager/suppliers";
        }
        model.addAttribute("supplier", supplier);
        return "shop-manager/edit-supplier";
    }

    @GetMapping("/suppliers/details/{id}")
    public String supplierDetails(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        return supplierProfile(id, model, redirectAttributes);
    }

    @GetMapping("/suppliers/profile/{id}")
    public String supplierProfile(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Supplier supplier = supplierRepository.findById(id).orElse(null);
        if (supplier == null) {
            redirectAttributes.addFlashAttribute("error", "Supplier not found");
            return "redirect:/shop-manager/suppliers";
        }
        model.addAttribute("supplier", supplier);
        model.addAttribute("purchases", purchaseRepository.findBySupplierOrderByPurchaseDateDesc(supplier));
        model.addAttribute("performance", supplierService.getPerformance(supplier));
        return "shop-manager/supplier-profile";
    }

    @PostMapping("/suppliers/update")
    public String updateSupplier(@ModelAttribute Supplier supplier, RedirectAttributes redirectAttributes) {
        try {
            supplierService.updateSupplier(supplier);
            redirectAttributes.addFlashAttribute("success", "Supplier updated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating supplier: " + e.getMessage());
        }
        return "redirect:/shop-manager/suppliers";
    }

    @PostMapping("/suppliers/delete/{id}")
    public String deleteSupplier(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            supplierService.deleteSupplier(id);
            redirectAttributes.addFlashAttribute("success", "Supplier deleted successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting supplier: " + e.getMessage());
        }
        return "redirect:/shop-manager/suppliers";
    }

    @PostMapping("/suppliers/status/{id}")
    public String updateSupplierStatus(@PathVariable Long id,
                                       @RequestParam SupplierStatus status,
                                       RedirectAttributes redirectAttributes) {
        try {
            supplierService.updateStatus(id, status);
            redirectAttributes.addFlashAttribute("success", "Supplier status updated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating supplier status: " + e.getMessage());
        }
        return "redirect:/shop-manager/suppliers";
    }

    @GetMapping("/api/suppliers")
    @ResponseBody
    public List<Map<String, Object>> suppliersApi(@RequestParam(required = false) String search,
                                                  @RequestParam(required = false) String status) {
        return supplierService.findSuppliers(search, status).stream().map(supplier -> Map.<String, Object>of(
                "id", supplier.getId(),
                "supplierCode", supplier.getSupplierCode(),
                "businessName", supplier.getBusinessName(),
                "contactPerson", supplier.getContactPerson() == null ? "" : supplier.getContactPerson(),
                "phone", supplier.getPhoneNumber(),
                "email", supplier.getEmail(),
                "currentBalance", supplier.getCurrentBalance() == null ? BigDecimal.ZERO : supplier.getCurrentBalance(),
                "status", supplier.getStatus().name()
        )).toList();
    }

    @GetMapping("/purchases")
    public String purchases(Model model) {
        List<Purchase> purchases = purchaseRepository.findAll();
        
        // Calculate counts
        long completedCount = purchases.stream()
                .filter(purchase -> purchase.getStatus() == Purchase.PurchaseStatus.COMPLETED)
                .count();
        long pendingCount = purchases.stream()
                .filter(purchase -> purchase.getStatus() == Purchase.PurchaseStatus.PENDING)
                .count();
        
        model.addAttribute("purchases", purchases);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("pendingCount", pendingCount);
        
        return "shop-manager/purchases";
    }

    @GetMapping("/purchases/add")
    public String addPurchaseForm(Model model) {
        List<Supplier> suppliers = supplierRepository.findByActiveTrue();
        List<Stock> stocks = stockRepository.findAll();
        model.addAttribute("purchase", new Purchase());
        model.addAttribute("suppliers", suppliers);
        model.addAttribute("stocks", stocks);
        return "shop-manager/add-purchase";
    }

    @PostMapping("/purchases/add")
    public String addPurchase(@ModelAttribute Purchase purchase,
                             @RequestParam List<Long> stockIds,
                             @RequestParam List<Integer> quantities,
                             @RequestParam List<BigDecimal> unitPrices,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            User shopManager = (User) authentication.getPrincipal();
            purchase.setShopManager(shopManager);
            
            // Generate purchase ID
            String purchaseId = "PUR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            purchase.setPurchaseId(purchaseId);
            
            // Calculate total amount
            BigDecimal totalAmount = BigDecimal.ZERO;
            List<PurchaseItem> purchaseItems = new ArrayList<>();
            
            for (int i = 0; i < stockIds.size(); i++) {
                Long stockId = stockIds.get(i);
                Integer quantity = quantities.get(i);
                BigDecimal unitPrice = unitPrices.get(i);
                
                if (quantity > 0) {
                    Stock stock = stockRepository.findById(stockId).orElse(null);
                    if (stock != null) {
                        PurchaseItem purchaseItem = new PurchaseItem();
                        purchaseItem.setPurchase(purchase);
                        purchaseItem.setStock(stock);
                        purchaseItem.setQuantity(quantity);
                        purchaseItem.setUnitPrice(unitPrice);
                        purchaseItem.setTotalPrice(unitPrice.multiply(BigDecimal.valueOf(quantity)));
                        
                        purchaseItems.add(purchaseItem);
                        totalAmount = totalAmount.add(purchaseItem.getTotalPrice());
                        
                        // Update stock quantity
                        stock.setQuantity(stock.getQuantity() + quantity);
                        stockRepository.save(stock);
                    }
                }
            }
            
            purchase.setPurchaseItems(purchaseItems);
            purchase.setTotalAmount(totalAmount);
            purchase.setStatus(Purchase.PurchaseStatus.COMPLETED);
            
            purchaseRepository.save(purchase);
            redirectAttributes.addFlashAttribute("success", "Purchase added successfully. Purchase ID: " + purchaseId);
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error adding purchase: " + e.getMessage());
        }
        return "redirect:/shop-manager/purchases";
    }
}
