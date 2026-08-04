package com.example.webfootware.service;

import com.example.webfootware.entity.*;
import com.example.webfootware.observer.StockManager;
import com.example.webfootware.repository.SalesRepository;
import com.example.webfootware.repository.SalesReturnRepository;
import com.example.webfootware.repository.StockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class SalesService {
    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private SalesRepository salesRepository;

    @Autowired
    private SalesReturnRepository salesReturnRepository;

    @Autowired
    private StockManager stockManager;
    @Autowired
    private PromotionService promotionService;

    @Transactional
    public Sales createSale(String stockIds,
                            String quantities,
                            Long promotionId,
                            BigDecimal discountAmount,
                            BigDecimal taxAmount,
                            Sales.PaymentMethod paymentMethod,
                            String customerName,
                            String customerPhone,
                            String customerEmail,
                            User salesAssistant) {
        String[] stockIdArray = stockIds.split(",");
        String[] quantityArray = quantities.split(",");

        if (stockIdArray.length != quantityArray.length) {
            throw new IllegalArgumentException("Invalid cart data provided");
        }

        Sales sales = new Sales();
        sales.setInvoiceId("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        sales.setSalesAssistant(salesAssistant);
        sales.setSaleDate(LocalDateTime.now());
        sales.setPaymentMethod(paymentMethod == null ? Sales.PaymentMethod.CASH : paymentMethod);
        sales.setCustomerName(customerName == null || customerName.isBlank() ? "Walk-in Customer" : customerName);
        sales.setCustomerPhone(customerPhone);
        sales.setCustomerEmail(customerEmail);

        BigDecimal subtotal = BigDecimal.ZERO;
        List<SalesItem> items = new ArrayList<>();

        for (int i = 0; i < stockIdArray.length; i++) {
            Long stockId = Long.parseLong(stockIdArray[i]);
            Integer quantity = Integer.parseInt(quantityArray[i]);
            if (quantity <= 0) {
                continue;
            }

            Stock stock = stockRepository.findById(stockId)
                    .orElseThrow(() -> new IllegalArgumentException("Product not found: " + stockId));

            if (stock.getQuantity() < quantity) {
                throw new IllegalArgumentException("Insufficient stock for " + stock.getItemName()
                        + ". Available: " + stock.getQuantity() + ", requested: " + quantity);
            }

            SalesItem item = new SalesItem();
            item.setSales(sales);
            item.setStock(stock);
            item.setQuantity(quantity);
            item.setUnitPrice(stock.getPrice());
            item.setTotalPrice(stock.getPrice().multiply(BigDecimal.valueOf(quantity)));
            item.setCostPriceSnapshot(stock.getProduct() != null ? stock.getProduct().getCostPrice() : stock.getCostPrice());
            items.add(item);
            subtotal = subtotal.add(item.getTotalPrice());

            Stock oldStock = copyStock(stock);
            stock.setQuantity(stock.getQuantity() - quantity);
            if (stock.getProduct() != null) {
                stock.setAvailableQuantity(stock.getQuantity());
            }
            stock.setUpdatedAt(LocalDateTime.now());
            Stock updatedStock = stockRepository.save(stock);
            stockManager.notifyStockUpdated(oldStock, updatedStock);
            if (updatedStock.isLowStock()) {
                stockManager.notifyStockLow(updatedStock);
            }
        }

        if (items.isEmpty()) {
            throw new IllegalArgumentException("Please add at least one product to the sale");
        }

        Promotion appliedPromotion = promotionId == null ? promotionService.bestPromotion(items, subtotal)
                : promotionService.lockValid(promotionId);
        BigDecimal safeDiscount = appliedPromotion == null ? BigDecimal.ZERO
                : promotionService.discount(appliedPromotion, items, subtotal);
        BigDecimal safeTax = taxAmount == null ? BigDecimal.ZERO : taxAmount.max(BigDecimal.ZERO);
        if (safeDiscount.compareTo(subtotal) > 0) {
            throw new IllegalArgumentException("Discount cannot be greater than subtotal");
        }

        sales.setSalesItems(items);
        sales.setPromotion(appliedPromotion);
        sales.setTotalAmount(subtotal);
        sales.setDiscountAmount(safeDiscount.setScale(2, RoundingMode.HALF_UP));
        sales.setTaxAmount(safeTax.setScale(2, RoundingMode.HALF_UP));
        sales.setFinalAmount(subtotal.subtract(safeDiscount).add(safeTax).setScale(2, RoundingMode.HALF_UP));

        Sales saved = salesRepository.save(sales);
        if (appliedPromotion != null) promotionService.increment(appliedPromotion);
        return saved;
    }

    @Transactional
    public SalesReturn returnSaleItem(String invoiceId, Long salesItemId, Integer quantity, String reason, User processedBy) {
        Sales sales = salesRepository.findByInvoiceIdWithDetails(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + invoiceId));

        SalesItem item = sales.getSalesItems().stream()
                .filter(salesItem -> salesItem.getId().equals(salesItemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Sale item not found"));

        if (quantity == null || quantity <= 0 || quantity > item.getQuantity()) {
            throw new IllegalArgumentException("Return quantity must be between 1 and " + item.getQuantity());
        }

        Stock stock = item.getStock();
        Stock oldStock = copyStock(stock);
        stock.setQuantity(stock.getQuantity() + quantity);
        if (stock.getProduct() != null) {
            stock.setAvailableQuantity(stock.getQuantity());
        }
        stock.setUpdatedAt(LocalDateTime.now());
        Stock updatedStock = stockRepository.save(stock);
        stockManager.notifyStockUpdated(oldStock, updatedStock);

        SalesReturn salesReturn = new SalesReturn();
        salesReturn.setReturnId("RET-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        salesReturn.setSales(sales);
        salesReturn.setSalesItem(item);
        salesReturn.setStock(stock);
        salesReturn.setProcessedBy(processedBy);
        salesReturn.setQuantity(quantity);
        salesReturn.setReason(reason);
        salesReturn.setRefundAmount(item.getUnitPrice().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP));

        sales.setReturned(true);
        salesRepository.save(sales);
        return salesReturnRepository.save(salesReturn);
    }

    public LocalDateTime startOfToday() {
        return LocalDate.now().atStartOfDay();
    }

    public LocalDateTime startOfWeek() {
        return LocalDate.now().minusDays(6).atStartOfDay();
    }

    public LocalDateTime startOfMonth() {
        return LocalDate.now().withDayOfMonth(1).atStartOfDay();
    }

    public LocalDateTime endOfToday() {
        return LocalDate.now().atTime(23, 59, 59);
    }

    private Stock copyStock(Stock stock) {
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
        return oldStock;
    }
}
