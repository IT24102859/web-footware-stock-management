package com.example.webfootware.controller;

import com.example.webfootware.entity.Promotion;
import com.example.webfootware.entity.Sales;
import com.example.webfootware.entity.SalesReturn;
import com.example.webfootware.entity.Stock;
import com.example.webfootware.entity.User;
import com.example.webfootware.entity.PaymentStatus;
import com.example.webfootware.entity.SaleStatus;
import com.example.webfootware.entity.ReturnCondition;
import com.example.webfootware.entity.RefundMethod;
import com.example.webfootware.repository.PromotionRepository;
import com.example.webfootware.repository.SalesRepository;
import com.example.webfootware.repository.SalesReturnRepository;
import com.example.webfootware.repository.StockRepository;
import com.example.webfootware.repository.UserRepository;
import com.example.webfootware.service.SalesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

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
    private SalesReturnRepository salesReturnRepository;

    @Autowired
    private SalesService salesService;
    @Autowired
    private UserRepository userRepository;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Stock> availableStocks = stockRepository.findAll();
        List<Promotion> activePromotions = getActivePromotions();
        LocalDateTime endOfToday = salesService.endOfToday();

        model.addAttribute("availableStocks", availableStocks);
        model.addAttribute("activePromotions", activePromotions);
        model.addAttribute("todayRevenue", defaultAmount(salesRepository.getTotalRevenueByDateRange(salesService.startOfToday(), endOfToday)));
        model.addAttribute("weeklyRevenue", defaultAmount(salesRepository.getTotalRevenueByDateRange(salesService.startOfWeek(), endOfToday)));
        model.addAttribute("monthlyRevenue", defaultAmount(salesRepository.getTotalRevenueByDateRange(salesService.startOfMonth(), endOfToday)));
        model.addAttribute("todaySalesCount", defaultLong(salesRepository.getTotalSalesCountByDateRange(salesService.startOfToday(), endOfToday)));
        model.addAttribute("weeklySalesCount", defaultLong(salesRepository.getTotalSalesCountByDateRange(salesService.startOfWeek(), endOfToday)));
        model.addAttribute("monthlySalesCount", defaultLong(salesRepository.getTotalSalesCountByDateRange(salesService.startOfMonth(), endOfToday)));
        model.addAttribute("todayItemsSold", defaultLong(salesRepository.getTotalItemsSoldByDateRange(salesService.startOfToday(), endOfToday)));
        model.addAttribute("recentSales", salesRepository.findAllWithDetailsOrderBySaleDateDesc().stream().limit(8).toList());
        return "dashboard";
    }

    @GetMapping("/stocks")
    public String stocks(Model model, @RequestParam(required = false) String search) {
        List<Stock> stocks = (search != null && !search.trim().isEmpty())
                ? stockRepository.searchByItemNameOrId(search)
                : stockRepository.findAll();
        model.addAttribute("stocks", stocks);
        model.addAttribute("search", search);
        return "sales-assistant/stocks";
    }

    @GetMapping({"/sales/process", "/sales/new"})
    public String processSalesForm(Model model, @RequestParam(required = false) String search) {
        List<Stock> availableStocks = saleableStocks(search);
        model.addAttribute("availableStocks", availableStocks);
        model.addAttribute("activePromotions", getActivePromotions());
        model.addAttribute("search", search);
        model.addAttribute("paymentMethods", Sales.PaymentMethod.values());
        return "sales-assistant/process-sales";
    }

    @PostMapping("/sales/process")
    @PreAuthorize("hasAuthority('SALE_CREATE')")
    public String processSales(@RequestParam String stockIds,
                               @RequestParam String quantities,
                               @RequestParam(required = false) Long promotionId,
                               @RequestParam(required = false, defaultValue = "0") BigDecimal discountAmount,
                               @RequestParam(required = false, defaultValue = "0") BigDecimal taxAmount,
                               @RequestParam(required = false, defaultValue = "CASH") Sales.PaymentMethod paymentMethod,
                               @RequestParam(required = false) String paymentReference,
                               @RequestParam(required = false) BigDecimal amountReceived,
                               @RequestParam(required = false) Long customerId,
                               @RequestParam(required = false) String customerName,
                               @RequestParam(required = false) String customerPhone,
                               @RequestParam(required = false) String customerEmail,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        try {
            User salesAssistant = currentUser(authentication);

            Sales sales = salesService.createSale(
                    stockIds,
                    quantities,
                    promotionId,
                    taxAmount,
                    paymentMethod,
                    paymentReference,
                    amountReceived,
                    customerId,
                    customerName,
                    customerPhone,
                    customerEmail,
                    salesAssistant
            );

            redirectAttributes.addFlashAttribute("success", "Sales processed successfully. Invoice ID: " + sales.getInvoiceId());
            return "redirect:/sales-assistant/sales/invoice/" + sales.getInvoiceId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error processing sales: " + e.getMessage());
            return "redirect:/sales-assistant/sales/process";
        }
    }

    @GetMapping("/sales/history")
    public String salesHistory(Model model, @RequestParam(required = false) String search,
                               @RequestParam(required = false) Sales.PaymentMethod paymentMethod,
                               @RequestParam(required = false) PaymentStatus paymentStatus,
                               @RequestParam(required = false) SaleStatus saleStatus,
                               @RequestParam(required = false) LocalDate fromDate,
                               @RequestParam(required = false) LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) throw new IllegalArgumentException("Start date cannot be after end date");
        List<Sales> salesList = (search != null && !search.isBlank())
                ? salesRepository.searchSalesWithDetails(search)
                : salesRepository.findAllWithDetailsOrderBySaleDateDesc();
        salesList = salesList.stream().filter(s -> paymentMethod == null || s.getPaymentMethod() == paymentMethod)
                .filter(s -> paymentStatus == null || s.getPaymentStatus() == paymentStatus)
                .filter(s -> saleStatus == null || s.getSaleStatus() == saleStatus)
                .filter(s -> fromDate == null || !s.getSaleDate().toLocalDate().isBefore(fromDate))
                .filter(s -> toDate == null || !s.getSaleDate().toLocalDate().isAfter(toDate)).toList();
        model.addAttribute("salesList", salesList);
        model.addAttribute("search", search);
        model.addAttribute("paymentMethod", paymentMethod); model.addAttribute("paymentStatus", paymentStatus);
        model.addAttribute("saleStatus", saleStatus); model.addAttribute("fromDate", fromDate); model.addAttribute("toDate", toDate);
        model.addAttribute("paymentMethods", Sales.PaymentMethod.values()); model.addAttribute("paymentStatuses", PaymentStatus.values());
        model.addAttribute("saleStatuses", SaleStatus.values());
        return "sales-assistant/sales-history";
    }

    @GetMapping({"/sales/invoice/{invoiceId}", "/sales/{invoiceId}", "/sales/{invoiceId}/receipt"})
    public String viewInvoice(@PathVariable String invoiceId, Model model, RedirectAttributes redirectAttributes) {
        Sales sales = salesRepository.findByInvoiceIdWithDetails(invoiceId)
                .orElseGet(() -> salesRepository.findByInvoiceId(invoiceId).orElse(null));

        if (sales == null) {
            redirectAttributes.addFlashAttribute("error", "Invoice not found: " + invoiceId);
            return "redirect:/sales-assistant/sales/history";
        }

        model.addAttribute("sales", sales);
        return "sales-assistant/invoice";
    }

    @GetMapping("/sales/returns")
    public String returnSales(Model model, @RequestParam(required = false) String invoiceId) {
        Sales sales = null;
        if (invoiceId != null && !invoiceId.isBlank()) {
            sales = salesRepository.findByInvoiceIdWithDetails(invoiceId).orElse(null);
        }
        model.addAttribute("invoiceId", invoiceId);
        model.addAttribute("sales", sales);
        model.addAttribute("returns", salesReturnRepository.findAllWithDetails());
        model.addAttribute("returnConditions", ReturnCondition.values());
        model.addAttribute("refundMethods", RefundMethod.values());
        return "sales-assistant/return-sales";
    }

    @PostMapping("/sales/returns")
    @PreAuthorize("hasAnyAuthority('SALE_RETURN','SALE_REFUND')")
    public String processReturn(@RequestParam String invoiceId,
                                @RequestParam Long salesItemId,
                                @RequestParam Integer quantity,
                                @RequestParam(required = false) String reason,
                                @RequestParam(required = false, defaultValue = "RESTOCKABLE") ReturnCondition condition,
                                @RequestParam(required = false, defaultValue = "CASH") RefundMethod refundMethod,
                                @RequestParam(required = false) String refundReference,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        try {
            User user = currentUser(authentication);
            SalesReturn salesReturn = salesService.returnSaleItem(invoiceId, salesItemId, quantity, reason, condition, refundMethod, refundReference, user);
            redirectAttributes.addFlashAttribute("success", "Return processed successfully. Return ID: " + salesReturn.getReturnId());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error processing return: " + e.getMessage());
        }
        return "redirect:/sales-assistant/sales/returns?invoiceId=" + invoiceId;
    }

    @GetMapping("/sales/api/products")
    @ResponseBody
    public List<Map<String, Object>> searchProductsApi(@RequestParam(required = false) String search) {
        List<Stock> stocks = (search != null && !search.isBlank())
                ? stockRepository.searchByItemNameOrId(search)
                : stockRepository.findAll();
        return stocks.stream().filter(s -> s.getProduct() != null && !s.getProduct().isDeleted()
                && s.getProduct().getStatus() == com.example.webfootware.entity.ProductStatus.ACTIVE
                && (s.getVariant() == null || s.getVariant().getStatus() == com.example.webfootware.entity.ProductStatus.ACTIVE))
                .map(stock -> { Map<String,Object> item=new LinkedHashMap<>(); item.put("id",stock.getId());
                    item.put("productId",stock.getProduct().getProductCode()); item.put("productCode",stock.getProduct().getProductCode());
                    item.put("sku",stock.getSku()); item.put("barcode",stock.getBarcode()); item.put("name",stock.getItemName());
                    item.put("size",stock.getSize()); item.put("colour",stock.getColour()); item.put("imagePath",stock.getImagePath());
                    item.put("category",stock.getProduct().getCategory().getCategoryName()); item.put("price",stock.getEffectiveSellingPrice());
                    item.put("quantity",stock.getAvailableQuantity()); item.put("status",stock.isOutOfStock()?"Out of Stock":stock.isLowStock()?"Low Stock":"In Stock");return item;}).toList();
    }

    @GetMapping("/sales/api/invoices")
    @ResponseBody
    public List<Map<String, Object>> searchInvoicesApi(@RequestParam(required = false) String search) {
        List<Sales> salesList = (search != null && !search.isBlank())
                ? salesRepository.searchSalesWithDetails(search)
                : salesRepository.findAllWithDetailsOrderBySaleDateDesc();
        return salesList.stream().map(sale -> Map.<String, Object>of(
                "invoiceId", sale.getInvoiceId(),
                "customerName", sale.getCustomerName(),
                "paymentMethod", sale.getPaymentMethod().name(),
                "total", sale.getFinalAmount(),
                "saleDate", sale.getSaleDate().toString(),
                "returned", sale.isReturned()
        )).toList();
    }

    @GetMapping("/promotions")
    public String promotions(Model model) {
        model.addAttribute("promotions", getActivePromotions());
        return "sales-assistant/promotions";
    }

    @GetMapping("/promotions/debug")
    public String debugPromotions(Model model) {
        model.addAttribute("allPromotions", promotionRepository.findAll());
        return "sales-assistant/debug-promotions";
    }

    private List<Promotion> getActivePromotions() {
        LocalDate today = LocalDate.now();
        List<Promotion> activePromotions = promotionRepository.findActivePromotions(today);
        List<Promotion> activePromotionsIgnoreUsage = promotionRepository.findActivePromotionsIgnoreUsage(today);
        return activePromotionsIgnoreUsage.size() > activePromotions.size()
                ? activePromotionsIgnoreUsage
                : activePromotions;
    }

    private BigDecimal calculateSubtotal(String stockIds, String quantities) {
        String[] stockIdArray = stockIds.split(",");
        String[] quantityArray = quantities.split(",");
        BigDecimal subtotal = BigDecimal.ZERO;
        for (int i = 0; i < stockIdArray.length; i++) {
            Stock stock = stockRepository.findById(Long.parseLong(stockIdArray[i])).orElse(null);
            Integer quantity = Integer.parseInt(quantityArray[i]);
            if (stock != null && quantity > 0) {
                subtotal = subtotal.add(stock.getPrice().multiply(BigDecimal.valueOf(quantity)));
            }
        }
        return subtotal;
    }

    private BigDecimal defaultAmount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private Long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private User currentUser(Authentication authentication) {
        if (authentication == null) throw new IllegalArgumentException("Authenticated user is required");
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
    }

    private List<Stock> saleableStocks(String search) {
        List<Stock> source = search != null && !search.isBlank() ? stockRepository.searchByItemNameOrId(search) : stockRepository.findAll();
        return source.stream().filter(s -> s.getProduct() != null && !s.getProduct().isDeleted()
                && s.getProduct().getStatus() == com.example.webfootware.entity.ProductStatus.ACTIVE
                && (s.getVariant() == null || s.getVariant().getStatus() == com.example.webfootware.entity.ProductStatus.ACTIVE))
                .toList();
    }
}
