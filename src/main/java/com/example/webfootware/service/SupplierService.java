package com.example.webfootware.service;

import com.example.webfootware.entity.Purchase;
import com.example.webfootware.entity.Supplier;
import com.example.webfootware.entity.SupplierStatus;
import com.example.webfootware.repository.PurchaseRepository;
import com.example.webfootware.repository.SupplierRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Service
@Transactional
public class SupplierService {
    private static final Logger log = LoggerFactory.getLogger(SupplierService.class);
    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PurchaseRepository purchaseRepository;

    public List<Supplier> findSuppliers(String search, String status) {
        List<Supplier> suppliers = search != null && !search.isBlank()
                ? supplierRepository.searchSuppliers(search)
                : supplierRepository.findAll();

        if (status != null && !status.isBlank()) {
            SupplierStatus supplierStatus = SupplierStatus.valueOf(status.toUpperCase());
            return suppliers.stream().filter(supplier -> supplier.getStatus() == supplierStatus).toList();
        }
        return suppliers.stream().filter(supplier -> !supplier.isDeleted()).toList();
    }

    public Page<Supplier> findSuppliersPage(String search, SupplierStatus status, Pageable pageable) {
        return supplierRepository.findSuppliersPage(search, status, pageable);
    }

    public Supplier createSupplier(Supplier supplier) {
        validateSupplier(supplier, null);
        if (supplier.getSupplierCode() == null || supplier.getSupplierCode().isBlank()) {
            supplier.setSupplierCode(generateNextSupplierCode());
        }
        supplier.setSupplierId(supplier.getSupplierCode());
        supplier.setSupplierName(supplier.getBusinessName() == null || supplier.getBusinessName().isBlank() ? supplier.getSupplierName() : supplier.getBusinessName());
        supplier.setPhone(supplier.getPhoneNumber() == null || supplier.getPhoneNumber().isBlank() ? supplier.getPhone() : supplier.getPhoneNumber());
        supplier.setStatus(supplier.getStatus() == null ? SupplierStatus.ACTIVE : supplier.getStatus());
        supplier.setActive(supplier.getStatus() == SupplierStatus.ACTIVE);
        supplier.setCreatedAt(LocalDateTime.now());
        supplier.setUpdatedAt(LocalDateTime.now());
        if (supplier.getCurrentBalance() == null) {
            supplier.setCurrentBalance(BigDecimal.ZERO);
        }
        return supplierRepository.save(supplier);
    }

    public Supplier findById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found"));
    }

    public Supplier updateSupplier(Supplier supplier) {
        if (supplier == null || supplier.getId() == null) {
            throw new IllegalArgumentException("Supplier ID is required");
        }
        return updateSupplier(supplier.getId(), supplier);
    }

    public Supplier updateSupplier(Long id, Supplier supplier) {
        if (id == null) {
            throw new IllegalArgumentException("Supplier ID is required");
        }
        Supplier existing = findById(id);
        log.info("Updating supplier: pathId={}, loadedEntityId={}, supplierId={}, supplierCode={}",
                id, existing.getId(), existing.getSupplierId(), existing.getSupplierCode());
        validateSupplier(supplier, existing.getId());

        // Identity, business codes, creation metadata, and relationships belong to the managed entity.
        existing.setBusinessName(supplier.getBusinessName().trim());
        existing.setSupplierName(supplier.getBusinessName().trim());
        existing.setContactPerson(supplier.getContactPerson());
        existing.setEmail(supplier.getEmail());
        existing.setPhoneNumber(supplier.getPhoneNumber());
        existing.setPhone(supplier.getPhoneNumber());
        existing.setSecondaryPhoneNumber(supplier.getSecondaryPhoneNumber());
        existing.setAddress(supplier.getAddress());
        existing.setCity(supplier.getCity());
        existing.setState(supplier.getState());
        existing.setZipCode(supplier.getZipCode());
        existing.setCountry(supplier.getCountry());
        existing.setBusinessRegistrationNumber(supplier.getBusinessRegistrationNumber());
        existing.setPaymentTerms(supplier.getPaymentTerms());
        existing.setBankDetails(supplier.getBankDetails());
        existing.setBankName(supplier.getBankName());
        existing.setBankAccountNumber(supplier.getBankAccountNumber());
        existing.setProductsSupplied(supplier.getProductsSupplied());
        existing.setCurrentBalance(supplier.getCurrentBalance() == null ? BigDecimal.ZERO : supplier.getCurrentBalance());
        existing.setNotes(supplier.getNotes());
        existing.setStatus(supplier.getStatus() == null ? existing.getStatus() : supplier.getStatus());
        existing.setActive(existing.getStatus() == SupplierStatus.ACTIVE);
        existing.setUpdatedAt(LocalDateTime.now());
        Supplier saved = supplierRepository.saveAndFlush(existing);
        log.info("Supplier update completed: pathId={}, savedEntityId={}, supplierId={}",
                id, saved.getId(), saved.getSupplierId());
        return saved;
    }

    public void deleteSupplier(Long id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found"));
        if (purchaseRepository.countBySupplier(supplier) > 0) {
            supplier.setDeleted(true);
            supplier.setStatus(SupplierStatus.INACTIVE);
            supplier.setActive(false);
            supplier.setUpdatedAt(LocalDateTime.now());
            supplierRepository.save(supplier);
            return;
        }
        supplierRepository.delete(supplier);
    }

    public Supplier updateStatus(Long id, SupplierStatus status) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found"));
        supplier.setStatus(status);
        supplier.setActive(status == SupplierStatus.ACTIVE);
        supplier.setUpdatedAt(LocalDateTime.now());
        return supplierRepository.save(supplier);
    }

    public SupplierPerformance getPerformance(Supplier supplier) {
        BigDecimal totalPurchased = purchaseRepository.getTotalPurchasedBySupplier(supplier);
        long totalOrders = purchaseRepository.countBySupplier(supplier);
        long completedOrders = purchaseRepository.countBySupplierAndStatus(supplier, Purchase.PurchaseStatus.COMPLETED);
        long pendingOrders = purchaseRepository.countBySupplierAndStatus(supplier, Purchase.PurchaseStatus.PENDING);
        BigDecimal averageOrderValue = totalOrders == 0
                ? BigDecimal.ZERO
                : totalPurchased.divide(BigDecimal.valueOf(totalOrders), 2, java.math.RoundingMode.HALF_UP);
        return new SupplierPerformance(totalPurchased, totalOrders, completedOrders, pendingOrders, averageOrderValue);
    }

    private void validateSupplier(Supplier supplier, Long existingId) {
        String businessName = supplier.getBusinessName() == null || supplier.getBusinessName().isBlank()
                ? supplier.getSupplierName()
                : supplier.getBusinessName();
        if (businessName == null || businessName.isBlank()) {
            throw new IllegalArgumentException("Supplier business name is required");
        }
        if (supplier.getEmail() == null || supplier.getEmail().isBlank()) {
            throw new IllegalArgumentException("Supplier email is required");
        }
        String phone = supplier.getPhoneNumber() == null || supplier.getPhoneNumber().isBlank()
                ? supplier.getPhone()
                : supplier.getPhoneNumber();
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Supplier phone number is required");
        }
        if (supplier.getCurrentBalance() != null && supplier.getCurrentBalance().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Current balance cannot be negative");
        }
        if (supplier.getSupplierCode() != null && !supplier.getSupplierCode().isBlank()) {
            boolean duplicate = existingId == null
                    ? supplierRepository.existsBySupplierCode(supplier.getSupplierCode())
                    : supplierRepository.existsBySupplierCodeAndIdNot(supplier.getSupplierCode(), existingId);
            if (duplicate) {
                throw new IllegalArgumentException("Supplier code already exists: " + supplier.getSupplierCode());
            }
        }
    }

    private String generateNextSupplierCode() {
        int highest = supplierRepository.findAll().stream()
                .flatMap(supplier -> Stream.of(supplier.getSupplierCode(), supplier.getSupplierId()))
                .filter(code -> code != null)
                .mapToInt(this::supplierCodeNumber)
                .max()
                .orElse(0);
        String next = String.format("SUP-%04d", highest + 1);
        log.debug("Generated supplier code: highest={}, next='{}'", highest, next);
        return next;
    }

    private int supplierCodeNumber(String currentCode) {
        Matcher matcher = Pattern.compile("SUP-(\\d+)", Pattern.CASE_INSENSITIVE)
                .matcher(currentCode == null ? "" : currentCode);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }

    public record SupplierPerformance(
            BigDecimal totalPurchased,
            long totalOrders,
            long completedOrders,
            long pendingOrders,
            BigDecimal averageOrderValue
    ) {}
}
