package com.example.webfootware.controller;

import com.example.webfootware.entity.Supplier;
import com.example.webfootware.entity.SupplierStatus;
import com.example.webfootware.repository.PurchaseRepository;
import com.example.webfootware.repository.SupplierRepository;
import com.example.webfootware.service.SupplierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Controller
@RequestMapping("/it-technician/suppliers")
public class SupplierController {
    private static final Logger log = LoggerFactory.getLogger(SupplierController.class);

    @Autowired
    private SupplierService supplierService;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PurchaseRepository purchaseRepository;

    @GetMapping
    public String suppliers(Model model,
                            @RequestParam(required = false) String search,
                            @RequestParam(required = false) SupplierStatus status,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            @RequestParam(defaultValue = "businessName") String sort,
                            @RequestParam(defaultValue = "asc") String direction) {
        Sort.Direction sortDirection = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));
        Page<Supplier> supplierPage = supplierService.findSuppliersPage(search, status, pageable);
        List<Supplier> suppliers = supplierPage.getContent();

        long activeSupplierCount = suppliers.stream()
                .filter(supplier -> supplier.getStatus() == SupplierStatus.ACTIVE || supplier.isActive())
                .count();
        long inactiveSupplierCount = suppliers.stream()
                .filter(supplier -> supplier.getStatus() == SupplierStatus.INACTIVE || (!supplier.isActive() && supplier.getStatus() != SupplierStatus.BLOCKED))
                .count();
        long blockedSupplierCount = suppliers.stream()
                .filter(supplier -> supplier.getStatus() == SupplierStatus.BLOCKED)
                .count();

        model.addAttribute("suppliers", suppliers);
        model.addAttribute("supplierPage", supplierPage);
        model.addAttribute("activeSupplierCount", activeSupplierCount);
        model.addAttribute("inactiveSupplierCount", inactiveSupplierCount);
        model.addAttribute("blockedSupplierCount", blockedSupplierCount);
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("statuses", SupplierStatus.values());
        model.addAttribute("currentPage", page);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);

        return "it-technician/suppliers";
    }

    @GetMapping("/add")
    public String addSupplierForm(Model model) {
        model.addAttribute("supplier", new Supplier());
        model.addAttribute("statuses", SupplierStatus.values());
        return "it-technician/add-supplier";
    }

    @PostMapping("/add")
    public String addSupplier(@ModelAttribute Supplier supplier, RedirectAttributes redirectAttributes) {
        try {
            Supplier savedSupplier = supplierService.createSupplier(supplier);
            redirectAttributes.addFlashAttribute("success", "Supplier created successfully. Supplier Code: " + savedSupplier.getSupplierCode());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error creating supplier: " + e.getMessage());
        }
        return "redirect:/it-technician/suppliers";
    }

    @GetMapping("/details/{id}")
    public String supplierDetails(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Supplier supplier = supplierRepository.findById(id).orElse(null);
        if (supplier == null) {
            redirectAttributes.addFlashAttribute("error", "Supplier not found");
            return "redirect:/it-technician/suppliers";
        }
        model.addAttribute("supplier", supplier);
        model.addAttribute("purchases", purchaseRepository.findBySupplierOrderByPurchaseDateDesc(supplier));
        model.addAttribute("performance", supplierService.getPerformance(supplier));
        return "it-technician/supplier-details";
    }

    @GetMapping("/edit/{id}")
    public String editSupplierForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Supplier supplier = supplierRepository.findById(id).orElse(null);
        if (supplier == null) {
            redirectAttributes.addFlashAttribute("error", "Supplier not found");
            return "redirect:/it-technician/suppliers";
        }
        model.addAttribute("supplier", supplier);
        model.addAttribute("statuses", SupplierStatus.values());
        return "it-technician/edit-supplier";
    }

    @PostMapping({"/{id}/update", "/update"})
    public String updateSupplier(@PathVariable(required = false) Long id,
                                 @Valid @ModelAttribute("supplier") Supplier supplier,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        Long effectiveId = id != null ? id : supplier.getId();
        log.info("Supplier update request: pathId={}, formId={}, effectiveId={}", id, supplier.getId(), effectiveId);
        if (effectiveId == null) {
            bindingResult.reject("supplier.id", "Supplier ID is required");
        } else if (supplier.getId() != null && !effectiveId.equals(supplier.getId())) {
            bindingResult.reject("supplier.id", "Supplier ID does not match the requested supplier");
        }
        if (bindingResult.hasErrors()) {
            supplier.setId(effectiveId);
            model.addAttribute("statuses", SupplierStatus.values());
            return "it-technician/edit-supplier";
        }
        try {
            supplierService.updateSupplier(effectiveId, supplier);
            redirectAttributes.addFlashAttribute("success", "Supplier updated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating supplier: " + e.getMessage());
        }
        return "redirect:/it-technician/suppliers";
    }

    @PostMapping("/status/{id}")
    public String updateSupplierStatus(@PathVariable Long id,
                                       @RequestParam SupplierStatus status,
                                       RedirectAttributes redirectAttributes) {
        try {
            supplierService.updateStatus(id, status);
            redirectAttributes.addFlashAttribute("success", "Supplier status updated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating supplier status: " + e.getMessage());
        }
        return "redirect:/it-technician/suppliers";
    }

    @PostMapping("/delete/{id}")
    public String deleteSupplier(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            supplierService.deleteSupplier(id);
            redirectAttributes.addFlashAttribute("success", "Supplier deleted successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting supplier: " + e.getMessage());
        }
        return "redirect:/it-technician/suppliers";
    }
}
