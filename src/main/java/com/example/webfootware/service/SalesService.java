package com.example.webfootware.service;

import com.example.webfootware.entity.*;
import com.example.webfootware.observer.StockManager;
import com.example.webfootware.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class SalesService {
    private final StockRepository stocks;
    private final SalesRepository sales;
    private final SalesReturnRepository returns;
    private final PaymentRepository payments;
    private final StockMovementRepository movements;
    private final StockManager stockManager;
    private final PromotionService promotionService;
    private final CustomerRepository customers;
    private final LoyaltyService loyaltyService;
    private final BusinessSettingsService businessSettingsService;

    @Transactional
    public Sales createSale(String stockIds, String quantities, Long promotionId,
                            BigDecimal ignoredManualDiscount, BigDecimal taxAmount,
                            Sales.PaymentMethod paymentMethod, String customerName,
                            String customerPhone, String customerEmail, User cashier) {
        return createSale(stockIds, quantities, promotionId, taxAmount, paymentMethod,
                null, null, null, customerName, customerPhone, customerEmail, cashier);
    }

    @Transactional
    public Sales createSale(String stockIds, String quantities, Long promotionId,
                            BigDecimal taxAmount, Sales.PaymentMethod paymentMethod,
                            String paymentReference, BigDecimal amountReceived, Long customerId, String customerName,
                            String customerPhone, String customerEmail, User cashier) {
        if (cashier == null || cashier.getId() == null) throw new IllegalArgumentException("Authenticated cashier is required");
        Map<Long,Integer> cart = parseCart(stockIds, quantities);
        Sales sale = new Sales();
        BusinessSettings businessSettings=businessSettingsService.getCurrentSettings();
        sale.setInvoiceId(nextInvoice(businessSettings));
        sale.setSalesAssistant(cashier);
        sale.setSaleDate(LocalDateTime.now());
        sale.setPaymentMethod(paymentMethod == null ? Sales.PaymentMethod.CASH : paymentMethod);
        sale.setCustomerName(blank(customerName) ? "Walk-in Customer" : customerName.trim());
        sale.setCustomerPhone(trimToNull(customerPhone));
        sale.setCustomerEmail(trimToNull(customerEmail));
        sale.setSaleStatus(SaleStatus.COMPLETED);
        sale.setPaymentStatus(PaymentStatus.PAID);
        if(customerId!=null){Customer customer=customers.findById(customerId).orElseThrow(()->new IllegalArgumentException("Customer not found"));if(customer.getStatus()!=CustomerStatus.ACTIVE)throw new IllegalArgumentException("Only active customers can be selected");sale.setCustomer(customer);sale.setCustomerName(customer.getFullName());sale.setCustomerPhone(customer.getPhone());sale.setCustomerEmail(customer.getEmail());}

        List<SalesItem> items = new ArrayList<>();
        Map<Stock,Integer> before = new LinkedHashMap<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Long,Integer> line : cart.entrySet()) {
            Stock stock = stocks.findByIdForUpdate(line.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Stock item not found: " + line.getKey()));
            ensureSaleable(stock);
            int available = stock.getAvailableQuantity() == null ? 0 : stock.getAvailableQuantity();
            if (line.getValue() > available) throw new IllegalArgumentException("Insufficient stock for " + label(stock)
                    + ". Available: " + available + ", requested: " + line.getValue());
            BigDecimal unitPrice = stock.getEffectiveSellingPrice();
            if (unitPrice == null || unitPrice.signum() < 0) throw new IllegalArgumentException("Invalid price for " + label(stock));
            SalesItem item = new SalesItem();
            item.setSales(sale); item.setStock(stock); item.setQuantity(line.getValue()); item.setUnitPrice(unitPrice);
            item.setTotalPrice(unitPrice.multiply(BigDecimal.valueOf(line.getValue())).setScale(2, RoundingMode.HALF_UP));
            item.setLineTotal(item.getTotalPrice());item.setProductVariant(stock.getVariant());item.setProductNameSnapshot(stock.getItemName());
            item.setSkuSnapshot(stock.getSku());item.setSizeSnapshot(stock.getSize());item.setColourSnapshot(stock.getColour());
            item.setCostPriceSnapshot(stock.getVariant() != null ? stock.getVariant().getCostPrice() : stock.getCostPrice());
            items.add(item); subtotal = subtotal.add(item.getTotalPrice()); before.put(stock, available);
        }

        Promotion promotion = promotionId == null ? promotionService.bestPromotion(items, subtotal)
                : promotionService.lockValid(promotionId);
        BigDecimal discount = promotion == null ? BigDecimal.ZERO : promotionService.discount(promotion, items, subtotal);
        BigDecimal taxable=subtotal.subtract(discount);BigDecimal tax=BigDecimal.ZERO,total=taxable;
        if(businessSettings.isTaxEnabled()&&businessSettings.getTaxRate().signum()>0){BigDecimal rate=businessSettings.getTaxRate();if(businessSettings.isTaxInclusive())tax=taxable.multiply(rate).divide(BigDecimal.valueOf(100).add(rate),2,RoundingMode.HALF_UP);else{tax=taxable.multiply(rate).divide(BigDecimal.valueOf(100),2,RoundingMode.HALF_UP);total=taxable.add(tax);}}
        total=total.setScale(2,RoundingMode.HALF_UP);
        if(total.signum()<0)throw new IllegalArgumentException("Sale total cannot be negative");
        BigDecimal tender=sale.getPaymentMethod()==Sales.PaymentMethod.CASH?(amountReceived==null?total:amountReceived):total;
        if(tender.signum()<0||tender.compareTo(total)<0)throw new IllegalArgumentException("Amount received must cover the sale total");

        sale.setSalesItems(items); sale.setPromotion(promotion); sale.setTotalAmount(subtotal);
        sale.setDiscountAmount(discount);sale.setPromotionDiscountAmount(discount);sale.setProductDiscountAmount(BigDecimal.ZERO);sale.setInvoiceDiscountAmount(BigDecimal.ZERO);
        sale.setTaxAmount(tax.setScale(2, RoundingMode.HALF_UP));sale.setCurrencyCodeSnapshot(businessSettings.getCurrencyCode());sale.setCurrencySymbolSnapshot(businessSettings.getCurrencySymbol());sale.setTaxRateSnapshot(businessSettings.getTaxRate());sale.setTaxInclusiveSnapshot(businessSettings.isTaxInclusive());sale.setFinalAmount(total);sale.setAmountReceived(tender);sale.setBalanceAmount(tender.subtract(total).setScale(2,RoundingMode.HALF_UP));
        for(SalesItem item:items){BigDecimal ratio=subtotal.signum()==0?BigDecimal.ZERO:item.getTotalPrice().divide(subtotal,8,RoundingMode.HALF_UP);item.setPromotionDiscountAmount(discount.multiply(ratio).setScale(2,RoundingMode.HALF_UP));item.setDiscountAmount(BigDecimal.ZERO);item.setTaxAmount(tax.multiply(ratio).setScale(2,RoundingMode.HALF_UP));item.setLineTotal(item.getTotalPrice().subtract(item.getPromotionDiscountAmount()).add(item.getTaxAmount()));}
        Sales saved = sales.saveAndFlush(sale);

        for (SalesItem item : items) {
            Stock stock = item.getStock(); int oldQuantity = before.get(stock); int newQuantity = oldQuantity - item.getQuantity();
            Stock snapshot = snapshot(stock, oldQuantity);
            stock.setAvailableQuantity(newQuantity); stock.setQuantity(newQuantity);
            stock.setLastMovementType(StockMovementType.SALE.name());
            stock.setLastAdjustmentReason("Sale " + saved.getInvoiceId());
            stock.setUpdatedBy(cashier); stock.setLastUpdatedAt(saved.getSaleDate()); stock.setUpdatedAt(saved.getSaleDate());
            Stock updated = stocks.save(stock);
            movements.save(movement(updated, saved, cashier, StockMovementType.SALE, -item.getQuantity(), oldQuantity,
                    newQuantity, "Sold on " + saved.getInvoiceId()));
            stockManager.notifyStockUpdated(snapshot, updated);
            if (updated.isLowStock()) stockManager.notifyStockLow(updated);
        }

        Payment payment = new Payment(); payment.setSale(saved); payment.setMethod(saved.getPaymentMethod());
        payment.setType(PaymentType.SALE); payment.setStatus(PaymentStatus.PAID); payment.setAmount(total);
        payment.setReferenceNumber(trimToNull(paymentReference)); payment.setProcessedBy(cashier); payment.setProcessedAt(saved.getSaleDate());
        payments.save(payment);
        if (promotion != null) promotionService.increment(promotion);
        loyaltyService.earn(saved,cashier);
        return saved;
    }

    @Transactional
    public SalesReturn returnSaleItem(String invoiceId, Long salesItemId, Integer quantity, String reason, User user) {
        return returnSaleItem(invoiceId,salesItemId,quantity,reason,ReturnCondition.RESTOCKABLE,RefundMethod.CASH,null,user);
    }

    @Transactional
    public SalesReturn returnSaleItem(String invoiceId, Long salesItemId, Integer quantity, String reason,
                                      ReturnCondition condition, RefundMethod refundMethod, String refundReference, User user) {
        if (blank(reason)) throw new IllegalArgumentException("A return reason is required");
        Sales sale = sales.findByInvoiceIdWithDetails(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + invoiceId));
        SalesItem item = sale.getSalesItems().stream().filter(x -> x.getId().equals(salesItemId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Sale item not found"));
        long alreadyReturned = returns.returnedQuantity(item.getId());
        int remaining = item.getQuantity() - Math.toIntExact(alreadyReturned);
        if (quantity == null || quantity <= 0 || quantity > remaining)
            throw new IllegalArgumentException("Return quantity must be between 1 and " + remaining);

        Stock stock = stocks.findByIdForUpdate(item.getStock().getId())
                .orElseThrow(() -> new IllegalArgumentException("Stock item no longer exists"));
        int oldQuantity = stock.getAvailableQuantity() == null ? 0 : stock.getAvailableQuantity();
        ReturnCondition actualCondition=condition==null?ReturnCondition.RESTOCKABLE:condition;
        int newQuantity = actualCondition==ReturnCondition.RESTOCKABLE?oldQuantity+quantity:oldQuantity;
        BigDecimal lineRatio = item.getTotalPrice().divide(sale.getTotalAmount(), 8, RoundingMode.HALF_UP);
        BigDecimal lineNet = item.getTotalPrice().subtract(sale.getDiscountAmount().multiply(lineRatio))
                .add(sale.getTaxAmount().multiply(lineRatio));
        BigDecimal refund = lineNet.divide(BigDecimal.valueOf(item.getQuantity()), 8, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);

        SalesReturn result = new SalesReturn(); result.setReturnId(nextReturn()); result.setSales(sale); result.setSalesItem(item);
        result.setStock(stock); result.setProcessedBy(user); result.setQuantity(quantity); result.setReason(reason.trim());
        result.setRefundAmount(refund); result.setReturnDate(LocalDateTime.now()); result = returns.save(result);
        result.setCondition(actualCondition);result.setRefundMethod(refundMethod==null?RefundMethod.CASH:refundMethod);result.setRefundReference(trimToNull(refundReference));result=returns.save(result);

        StockMovementType returnType=actualCondition==ReturnCondition.RESTOCKABLE?StockMovementType.SALE_RETURN:actualCondition==ReturnCondition.DAMAGED?StockMovementType.DAMAGED_RETURN:StockMovementType.NON_RESELLABLE_RETURN;
        if(actualCondition==ReturnCondition.DAMAGED)stock.setDamagedQuantity((stock.getDamagedQuantity()==null?0:stock.getDamagedQuantity())+quantity);
        stock.setAvailableQuantity(newQuantity); stock.setQuantity(newQuantity); stock.setLastMovementType(returnType.name());
        stock.setLastAdjustmentReason("Return " + result.getReturnId()); stock.setUpdatedBy(user);
        stock.setLastUpdatedAt(result.getReturnDate()); stock.setUpdatedAt(result.getReturnDate()); stocks.save(stock);
        movements.save(movement(stock, sale, user, returnType, actualCondition==ReturnCondition.RESTOCKABLE?quantity:0, oldQuantity, newQuantity,
                "Return " + result.getReturnId() + ": " + reason.trim()));

        long totalSold = sale.getSalesItems().stream().mapToLong(SalesItem::getQuantity).sum();
        long totalReturned = sale.getSalesItems().stream().mapToLong(x -> returns.returnedQuantity(x.getId())).sum();
        sale.setReturned(totalReturned > 0); sale.setSaleStatus(totalReturned >= totalSold ? SaleStatus.FULLY_RETURNED : SaleStatus.PARTIALLY_RETURNED);
        BigDecimal refunded = returns.findBySalesInvoiceIdContainingIgnoreCase(invoiceId).stream()
                .filter(x -> x.getSales().getId().equals(sale.getId())).map(SalesReturn::getRefundAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        sale.setPaymentStatus(refunded.compareTo(sale.getFinalAmount()) >= 0 ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED);
        sales.save(sale);
        Payment payment = new Payment(); payment.setSale(sale); payment.setMethod(sale.getPaymentMethod()); payment.setType(PaymentType.REFUND);
        payment.setStatus(PaymentStatus.REFUNDED); payment.setAmount(refund.negate()); payment.setReferenceNumber(result.getReturnId());
        payment.setProcessedBy(user); payment.setProcessedAt(result.getReturnDate()); payments.save(payment);
        loyaltyService.reverse(result,user);
        return result;
    }

    private Map<Long,Integer> parseCart(String ids, String quantities) {
        if (blank(ids) || blank(quantities)) throw new IllegalArgumentException("Please add at least one product to the sale");
        String[] idValues=ids.split(","), quantityValues=quantities.split(",");
        if(idValues.length!=quantityValues.length) throw new IllegalArgumentException("Invalid cart data provided");
        Map<Long,Integer> result=new TreeMap<>();
        try { for(int i=0;i<idValues.length;i++){long id=Long.parseLong(idValues[i].trim());int q=Integer.parseInt(quantityValues[i].trim());if(q<=0)throw new IllegalArgumentException("Item quantity must be positive");result.merge(id,q,Integer::sum);} }
        catch(NumberFormatException ex){throw new IllegalArgumentException("Invalid cart quantity or stock identifier");}
        return result;
    }

    private void ensureSaleable(Stock stock){if(stock.getProduct()==null||stock.getProduct().isDeleted()||stock.getProduct().getStatus()!=ProductStatus.ACTIVE)throw new IllegalArgumentException("Product is not available for sale");if(stock.getVariant()!=null&&stock.getVariant().getStatus()!=ProductStatus.ACTIVE)throw new IllegalArgumentException("Variant is not available for sale");}
    private StockMovement movement(Stock stock,Sales sale,User user,StockMovementType type,int change,int before,int after,String reason){StockMovement m=new StockMovement();m.setStock(stock);m.setVariant(stock.getVariant());m.setSale(sale);m.setUpdatedBy(user);m.setMovementType(type);m.setQuantityChange(change);m.setQuantityBefore(before);m.setQuantityAfter(after);m.setReason(reason);m.setCreatedAt(LocalDateTime.now());return m;}
    private Stock snapshot(Stock stock,int quantity){Stock old=new Stock();old.setId(stock.getId());old.setItemId(stock.getItemId());old.setItemName(stock.getItemName());old.setType(stock.getType());old.setGender(stock.getGender());old.setQuantity(quantity);old.setPrice(stock.getPrice());old.setImagePath(stock.getImagePath());old.setLowStockThreshold(stock.getLowStockThreshold());return old;}
    private String label(Stock s){return s.getItemName()+" ("+s.getSize()+" / "+s.getColour()+", "+s.getSku()+")";}
    private String nextInvoice(BusinessSettings settings){String prefix=settings.getInvoicePrefix()+(settings.isIncludeYearInInvoice()?"-"+Year.now(businessSettingsService.zoneId()).getValue():"")+"-";long start=Math.max(1,settings.getInvoiceStartNumber());int padding=Math.max(3,settings.getInvoicePaddingLength());return sales.findTopByInvoiceIdStartingWithOrderByInvoiceIdDesc(prefix).map(Sales::getInvoiceId).map(x->{try{return prefix+String.format("%0"+padding+"d",Long.parseLong(x.substring(x.lastIndexOf('-')+1))+1);}catch(Exception e){return prefix+String.format("%0"+padding+"d",start);}}).orElse(prefix+String.format("%0"+padding+"d",start));}
    private String nextReturn(){String prefix="RET-"+Year.now().getValue()+"-";return returns.findTopByReturnIdStartingWithOrderByReturnIdDesc(prefix).map(SalesReturn::getReturnId).map(x->nextReference(x,prefix)).orElse(prefix+"000001");}
    private String nextReference(String current,String prefix){return prefix+String.format("%06d",Integer.parseInt(current.substring(current.lastIndexOf('-')+1))+1);}
    private boolean blank(String s){return s==null||s.isBlank();} private String trimToNull(String s){return blank(s)?null:s.trim();}
    public LocalDateTime startOfToday(){return LocalDate.now().atStartOfDay();} public LocalDateTime startOfWeek(){return LocalDate.now().minusDays(6).atStartOfDay();} public LocalDateTime startOfMonth(){return LocalDate.now().withDayOfMonth(1).atStartOfDay();} public LocalDateTime endOfToday(){return LocalDate.now().atTime(23,59,59);}
}
