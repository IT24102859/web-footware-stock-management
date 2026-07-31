package com.example.webfootware.service;

import com.example.webfootware.dto.ProductForm;
import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional
public class ProductService {
    private static final Pattern CODE = Pattern.compile("PRD-(\\d+)");
    private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg", "image/webp", "image/gif");
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final BrandRepository brands;
    private final SupplierRepository suppliers;
    private final Path imageDirectory = Path.of("uploads", "products").toAbsolutePath().normalize();

    public ProductService(ProductRepository products, CategoryRepository categories,
                          BrandRepository brands, SupplierRepository suppliers) {
        this.products = products;
        this.categories = categories;
        this.brands = brands;
        this.suppliers = suppliers;
    }

    @Transactional(readOnly = true)
    public Page<Product> search(String search, Long categoryId, Long brandId, Long supplierId,
                                Gender gender, FootwearType type, ProductStatus status, Pageable pageable) {
        return products.search(trimToNull(search), categoryId, brandId, supplierId, gender, type, status, pageable);
    }

    @Transactional(readOnly = true)
    public Product get(Long id) {
        return products.findVisibleById(id).orElseThrow(() -> new IllegalArgumentException("Product not found"));
    }

    public synchronized Product create(ProductForm form, MultipartFile image) {
        Product product = new Product();
        String code = nextCode();
        apply(product, form, true);
        product.setProductCode(code);
        product.setSku(trimToNull(form.getSku()) == null ? "SKU-" + code.substring(4) : form.getSku().trim());
        validateUnique(product, null);
        product.setImagePath(storeImage(image));
        return products.saveAndFlush(product);
    }

    public Product update(Long id, ProductForm form, MultipartFile image) {
        Product product = get(id);
        apply(product, form, false);
        product.setSku(trimToNull(form.getSku()) == null ? product.getSku() : form.getSku().trim());
        validateUnique(product, id);
        if (image != null && !image.isEmpty()) {
            String previous = product.getImagePath();
            product.setImagePath(storeImage(image));
            deleteImage(previous);
        }
        return products.saveAndFlush(product);
    }

    public Product setStatus(Long id, ProductStatus status) {
        Product product = get(id);
        product.setStatus(status);
        return products.save(product);
    }

    public void delete(Long id) {
        Product product = get(id);
        product.setDeleted(true);
        product.setStatus(ProductStatus.INACTIVE);
        products.save(product);
    }

    @Transactional(readOnly = true)
    public ProductForm toForm(Product p) {
        ProductForm form = new ProductForm();
        form.setId(p.getId());
        form.setProductName(p.getProductName());
        form.setDescription(p.getDescription());
        form.setSku(p.getSku());
        form.setBarcode(p.getBarcode());
        form.setCategoryId(p.getCategory().getId());
        form.setBrandId(p.getBrand().getId());
        form.setSupplierId(p.getSupplier().getId());
        form.setSize(p.getSize());
        form.setColour(p.getColour());
        form.setGender(p.getGender());
        form.setFootwearType(p.getFootwearType());
        form.setCostPrice(p.getCostPrice());
        form.setSellingPrice(p.getSellingPrice());
        form.setMinimumStockLevel(p.getMinimumStockLevel());
        form.setReorderLevel(p.getReorderLevel());
        form.setStorageLocation(p.getStorageLocation());
        form.setStatus(p.getStatus());
        return form;
    }

    public long count() { return products.countByDeletedFalse(); }
    public long count(ProductStatus status) { return products.countByStatusAndDeletedFalse(status); }

    private void apply(Product product, ProductForm form, boolean creating) {
        Category category = categories.findById(form.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Selected category does not exist"));
        Brand brand = brands.findById(form.getBrandId())
                .orElseThrow(() -> new IllegalArgumentException("Selected brand does not exist"));
        Supplier supplier = suppliers.findById(form.getSupplierId())
                .orElseThrow(() -> new IllegalArgumentException("Selected supplier does not exist"));
        if (creating || product.getCategory() == null || !product.getCategory().getId().equals(category.getId())) {
            if (category.getStatus() != CategoryStatus.ACTIVE) throw new IllegalArgumentException("Selected category is inactive");
        }
        if (creating || product.getBrand() == null || !product.getBrand().getId().equals(brand.getId())) {
            if (brand.getStatus() != BrandStatus.ACTIVE) throw new IllegalArgumentException("Selected brand is inactive");
        }
        if (creating || product.getSupplier() == null || !product.getSupplier().getId().equals(supplier.getId())) {
            if (supplier.getStatus() != SupplierStatus.ACTIVE || supplier.isDeleted())
                throw new IllegalArgumentException("Selected supplier is inactive");
        }
        product.setProductName(form.getProductName().trim());
        product.setDescription(trimToNull(form.getDescription()));
        product.setBarcode(trimToNull(form.getBarcode()));
        product.setCategory(category);
        product.setBrand(brand);
        product.setSupplier(supplier);
        product.setSize(trimToNull(form.getSize()));
        product.setColour(trimToNull(form.getColour()));
        product.setGender(form.getGender());
        product.setFootwearType(form.getFootwearType());
        product.setCostPrice(form.getCostPrice());
        product.setSellingPrice(form.getSellingPrice());
        product.setMinimumStockLevel(form.getMinimumStockLevel());
        product.setReorderLevel(form.getReorderLevel());
        product.setStorageLocation(trimToNull(form.getStorageLocation()));
        product.setStatus(form.getStatus() == null ? ProductStatus.ACTIVE : form.getStatus());
    }

    private void validateUnique(Product p, Long id) {
        boolean duplicateSku = id == null ? products.existsBySkuIgnoreCase(p.getSku())
                : products.existsBySkuIgnoreCaseAndIdNot(p.getSku(), id);
        if (duplicateSku) throw new IllegalArgumentException("SKU already exists");
        if (p.getBarcode() != null) {
            boolean duplicateBarcode = id == null ? products.existsByBarcodeIgnoreCase(p.getBarcode())
                    : products.existsByBarcodeIgnoreCaseAndIdNot(p.getBarcode(), id);
            if (duplicateBarcode) throw new IllegalArgumentException("Barcode already exists");
        }
    }

    private String nextCode() {
        return products.findTopByProductCodeStartingWithOrderByProductCodeDesc("PRD-")
                .map(Product::getProductCode).map(this::increment).orElse("PRD-0001");
    }

    private String increment(String current) {
        Matcher matcher = CODE.matcher(current == null ? "" : current.trim());
        return matcher.matches() ? String.format("PRD-%04d", Integer.parseInt(matcher.group(1)) + 1) : "PRD-0001";
    }

    private String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) return null;
        if (!IMAGE_TYPES.contains(file.getContentType())) throw new IllegalArgumentException("Image must be PNG, JPG, WEBP, or GIF");
        if (file.getSize() > 5L * 1024 * 1024) throw new IllegalArgumentException("Image must not exceed 5 MB");
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = original.contains(".") ? original.substring(original.lastIndexOf('.')).toLowerCase() : ".img";
        String filename = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(imageDirectory);
            Files.copy(file.getInputStream(), imageDirectory.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/products/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store product image", ex);
        }
    }

    private void deleteImage(String path) {
        if (path == null || !path.startsWith("/uploads/products/")) return;
        try { Files.deleteIfExists(imageDirectory.resolve(Path.of(path).getFileName())); } catch (IOException ignored) { }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
