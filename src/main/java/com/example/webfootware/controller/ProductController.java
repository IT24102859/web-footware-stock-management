package com.example.webfootware.controller;

import com.example.webfootware.dto.ProductForm;
import com.example.webfootware.dto.ProductVariantForm;
import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import com.example.webfootware.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
@RequestMapping("/management/products")
public class ProductController {
    private static final Set<String> SORTS = Set.of("productName", "sellingPrice", "costPrice", "productCode", "createdAt");
    private final ProductService service;
    private final CategoryRepository categories;
    private final BrandRepository brands;
    private final SupplierRepository suppliers;
    private final StockRepository stocks;

    public ProductController(ProductService service, CategoryRepository categories,
                             BrandRepository brands, SupplierRepository suppliers, StockRepository stocks) {
        this.service = service;
        this.categories = categories;
        this.brands = brands;
        this.suppliers = suppliers;
        this.stocks = stocks;
    }

    @GetMapping
    public String list(Model model, Authentication auth,
                       @RequestParam(required = false) String search,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) Long brandId,
                       @RequestParam(required = false) Long supplierId,
                       @RequestParam(required = false) Gender gender,
                       @RequestParam(required = false) FootwearType footwearType,
                       @RequestParam(required = false) ProductStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "productName") String sort,
                       @RequestParam(defaultValue = "asc") String direction) {
        if (hasRole(auth, "ROLE_SALES_ASSISTANT")) status = ProductStatus.ACTIVE;
        sort = SORTS.contains(sort) ? sort : "productName";
        direction = "desc".equalsIgnoreCase(direction) ? "desc" : "asc";
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(5, size)),
                Sort.by(Sort.Direction.fromString(direction), sort));
        Page<Product> result = service.search(search, categoryId, brandId, supplierId, gender, footwearType, status, pageable);
        model.addAttribute("productPage", result);
        model.addAttribute("products", result.getContent());
        model.addAttribute("totalCount", service.count());
        model.addAttribute("activeCount", service.count(ProductStatus.ACTIVE));
        model.addAttribute("inactiveCount", service.count(ProductStatus.INACTIVE));
        model.addAttribute("discontinuedCount", service.count(ProductStatus.DISCONTINUED));
        model.addAttribute("categories", categories.findAll(Sort.by("categoryName")));
        model.addAttribute("brands", brands.findAll(Sort.by("brandName")));
        model.addAttribute("suppliers", suppliers.findAll(Sort.by("businessName")));
        model.addAttribute("genders", Gender.values());
        model.addAttribute("types", FootwearType.values());
        model.addAttribute("statuses", ProductStatus.values());
        model.addAttribute("sizeSystems", SizeSystem.values());
        model.addAttribute("search", search);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("brandId", brandId);
        model.addAttribute("supplierId", supplierId);
        model.addAttribute("gender", gender);
        model.addAttribute("footwearType", footwearType);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        addPermissions(model, auth);
        return "product/list";
    }

    @GetMapping("/add")
    public String add(Model model, Authentication auth) {
        ProductForm form = new ProductForm();
        form.getVariants().add(new ProductVariantForm());
        model.addAttribute("productForm", form);
        addFormOptions(model, null);
        addPermissions(model, auth);
        return "product/add";
    }

    @PostMapping("/add")
    public String create(@Valid @ModelAttribute ProductForm productForm, BindingResult binding,
                         @RequestParam(required = false) MultipartFile image,
                         Model model, Authentication auth, RedirectAttributes redirect) {
        if (binding.hasErrors()) return formError(model, auth, null, "product/add");
        try {
            Product saved = service.create(productForm, image);
            redirect.addFlashAttribute("success", "Product created successfully. Product Code: " + saved.getProductCode());
            return "redirect:/management/products";
        } catch (RuntimeException ex) {
            binding.reject("product.create", ex.getMessage());
            return formError(model, auth, null, "product/add");
        }
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model, Authentication auth, RedirectAttributes redirect) {
        try {
            Product product = service.get(id);
            model.addAttribute("product", product);
            Map<Long, Stock> variantStocks = new HashMap<>();
            product.getVariants().forEach(v -> stocks.findByVariantId(v.getId()).ifPresent(s -> variantStocks.put(v.getId(), s)));
            model.addAttribute("variantStocks", variantStocks);
            addPermissions(model, auth);
            return "product/details";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/management/products";
        }
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model, Authentication auth, RedirectAttributes redirect) {
        try {
            Product product = service.get(id);
            model.addAttribute("product", product);
            model.addAttribute("productForm", service.toForm(product));
            addFormOptions(model, product);
            addPermissions(model, auth);
            return "product/edit";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/management/products";
        }
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute ProductForm productForm,
                         BindingResult binding, @RequestParam(required = false) MultipartFile image,
                         Model model, Authentication auth, RedirectAttributes redirect) {
        productForm.setId(id);
        Product existing;
        try { existing = service.get(id); }
        catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/management/products";
        }
        if (binding.hasErrors()) return formError(model, auth, existing, "product/edit");
        try {
            service.update(id, productForm, image);
            redirect.addFlashAttribute("success", "Product updated successfully");
            return "redirect:/management/products/" + id;
        } catch (RuntimeException ex) {
            binding.reject("product.update", ex.getMessage());
            return formError(model, auth, existing, "product/edit");
        }
    }

    @PostMapping("/{id}/status")
    public String status(@PathVariable Long id, @RequestParam ProductStatus status, RedirectAttributes redirect) {
        try {
            service.setStatus(id, status);
            redirect.addFlashAttribute("success", "Product status changed to " + status);
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/management/products";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            service.delete(id);
            redirect.addFlashAttribute("success", "Product deleted successfully");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/management/products";
    }

    private String formError(Model model, Authentication auth, Product product, String view) {
        if (product != null) model.addAttribute("product", product);
        addFormOptions(model, product);
        addPermissions(model, auth);
        return view;
    }

    private void addFormOptions(Model model, Product current) {
        List<Category> categoryOptions = new ArrayList<>(categories.findByStatusOrderByCategoryNameAsc(CategoryStatus.ACTIVE));
        List<Brand> brandOptions = new ArrayList<>(brands.findByStatusOrderByBrandNameAsc(BrandStatus.ACTIVE));
        List<Supplier> supplierOptions = new ArrayList<>(suppliers.findAvailableByStatus(SupplierStatus.ACTIVE));
        if (current != null) {
            addIfMissing(categoryOptions, current.getCategory());
            addIfMissing(brandOptions, current.getBrand());
            addIfMissing(supplierOptions, current.getSupplier());
        }
        model.addAttribute("categories", categoryOptions);
        model.addAttribute("brands", brandOptions);
        model.addAttribute("suppliers", supplierOptions);
        model.addAttribute("genders", Gender.values());
        model.addAttribute("types", FootwearType.values());
        model.addAttribute("statuses", ProductStatus.values());
        model.addAttribute("sizeSystems", SizeSystem.values());
    }

    private <T> void addIfMissing(List<T> list, T value) {
        if (value != null && !list.contains(value)) list.add(value);
    }

    private void addPermissions(Model model, Authentication auth) {
        boolean full = hasRole(auth, "ROLE_IT_TECHNICIAN");
        boolean edit = full || hasRole(auth, "ROLE_WAREHOUSE_SUPERVISOR");
        model.addAttribute("canEditProducts", edit);
        model.addAttribute("canManageProductStatus", full);
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(role));
    }
}
