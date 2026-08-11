package com.example.webfootware.service;

import com.example.webfootware.dto.ProductForm;
import com.example.webfootware.dto.ProductVariantForm;
import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional
public class ProductService {
    private static final Pattern CODE = Pattern.compile("PRD-(\\d+)");
    private static final Pattern VARIANT_CODE = Pattern.compile("VAR-(\\d+)");
    private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg", "image/webp", "image/gif");
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final BrandRepository brands;
    private final SupplierRepository suppliers;
    private final ProductVariantRepository variants;
    private final Path imageDirectory = Path.of("uploads", "products").toAbsolutePath().normalize();

    public ProductService(ProductRepository products, CategoryRepository categories,
                          BrandRepository brands, SupplierRepository suppliers, ProductVariantRepository variants) {
        this.products = products;
        this.categories = categories;
        this.brands = brands;
        this.suppliers = suppliers;
        this.variants = variants;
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
        applyVariants(product, form.getVariants(), true);
        mirrorPrimaryVariant(product);
        product.setImagePath(storeImage(image));
        return products.saveAndFlush(product);
    }

    public synchronized Product update(Long id, ProductForm form, MultipartFile image) {
        Product product = get(id);
        apply(product, form, false);
        applyVariants(product, form.getVariants(), false);
        mirrorPrimaryVariant(product);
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
        form.setVariants(p.getVariants().stream().map(this::toVariantForm).toList());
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
        product.setCategory(category);
        product.setBrand(brand);
        product.setSupplier(supplier);
        product.setGender(form.getGender());
        product.setFootwearType(form.getFootwearType());
        product.setStorageLocation(trimToNull(form.getStorageLocation()));
        product.setStatus(form.getStatus() == null ? ProductStatus.ACTIVE : form.getStatus());
    }

    private void applyVariants(Product product, List<ProductVariantForm> forms, boolean creating) {
        if (forms == null || forms.isEmpty()) throw new IllegalArgumentException("Add at least one product variant");
        Set<String> combinations = new HashSet<>();
        Set<String> submittedSkus = new HashSet<>();
        Set<String> submittedBarcodes = new HashSet<>();
        Set<String> submittedVariantCodes = new HashSet<>();
        Map<Long, ProductVariant> existing = new HashMap<>();
        product.getVariants().forEach(v -> existing.put(v.getId(), v));

        for (ProductVariantForm form : forms) {
            SizeSystem sizeSystem = form.getSizeSystem() == null ? SizeSystem.EU : form.getSizeSystem();
            BigDecimal sizeValue = positive(form.getSizeValue(), "Variant size");
            String size = displaySize(sizeSystem, sizeValue);
            String colour = required(form.getColour(), "Variant colour is required");
            String combination = sizeSystem + "\u0000" + sizeValue.stripTrailingZeros().toPlainString()
                    + "\u0000" + colour.toLowerCase(Locale.ROOT);
            if (!combinations.add(combination)) throw new IllegalArgumentException("Duplicate size and colour combination: " + size + " / " + colour);

            ProductVariant variant;
            if (form.getId() == null) {
                variant = new ProductVariant();
                variant.setProduct(product);
                String variantCode = nextVariantCode(submittedVariantCodes);
                variant.setVariantCode(variantCode);
                submittedVariantCodes.add(variantCode);
                product.getVariants().add(variant);
            } else {
                variant = existing.get(form.getId());
                if (variant == null) throw new IllegalArgumentException("Invalid product variant selected");
            }
            String sku = trimToNull(form.getSku());
            if (sku == null) sku = generateSku(product.getProductCode(), size, colour, submittedSkus);
            String barcode = trimToNull(form.getBarcode());
            if (!submittedSkus.add(sku.toLowerCase(Locale.ROOT))) throw new IllegalArgumentException("Duplicate SKU: " + sku);
            if (barcode != null && !submittedBarcodes.add(barcode.toLowerCase(Locale.ROOT))) throw new IllegalArgumentException("Duplicate barcode: " + barcode);
            validateVariantUnique(variant, sku, barcode, sizeSystem, sizeValue, colour, product.getId());

            variant.setSize(size);
            variant.setSizeSystem(sizeSystem);
            variant.setSizeValue(sizeValue);
            variant.setColour(colour);
            variant.setSku(sku);
            variant.setBarcode(barcode);
            BigDecimal costPrice = positive(form.getCostPrice(), "Cost price");
            BigDecimal sellingPrice = positive(form.getSellingPrice(), "Selling price");
            if (sellingPrice.compareTo(costPrice) < 0) {
                throw new IllegalArgumentException("Selling price cannot be lower than cost price");
            }
            variant.setCostPrice(costPrice);
            variant.setSellingPrice(sellingPrice);
            variant.setMinimumStockLevel(nonNegative(form.getMinimumStockLevel(), "Minimum stock level"));
            variant.setReorderLevel(nonNegative(form.getReorderLevel(), "Reorder level"));
            variant.setStorageLocation(trimToNull(form.getStorageLocation()));
            variant.setStatus(form.getStatus() == null ? ProductStatus.ACTIVE : form.getStatus());
            if (!creating) variant.setLegacyMigrated(variant.isLegacyMigrated());
        }
    }

    private void validateVariantUnique(ProductVariant variant, String sku, String barcode,
                                       SizeSystem sizeSystem, BigDecimal sizeValue, String colour, Long productId) {
        boolean duplicateSku = variant.getId() == null ? variants.existsBySkuIgnoreCase(sku)
                : variants.existsBySkuIgnoreCaseAndIdNot(sku, variant.getId());
        if (duplicateSku) throw new IllegalArgumentException("SKU already exists: " + sku);
        if (barcode != null) {
            boolean duplicateBarcode = variant.getId() == null ? variants.existsByBarcodeIgnoreCase(barcode)
                    : variants.existsByBarcodeIgnoreCaseAndIdNot(barcode, variant.getId());
            if (duplicateBarcode) throw new IllegalArgumentException("Barcode already exists: " + barcode);
        }
        if (productId != null) {
            boolean duplicateCombination = variant.getId() == null
                    ? variants.existsByProductIdAndSizeSystemAndSizeValueAndColourIgnoreCase(productId, sizeSystem, sizeValue, colour)
                    : variants.existsByProductIdAndSizeSystemAndSizeValueAndColourIgnoreCaseAndIdNot(productId, sizeSystem, sizeValue, colour, variant.getId());
            if (duplicateCombination) throw new IllegalArgumentException("This size and colour combination already exists");
        }
    }

    private void mirrorPrimaryVariant(Product product) {
        ProductVariant primary = product.getVariants().get(0);
        product.setSku(primary.getSku());
        product.setBarcode(primary.getBarcode());
        product.setSize(primary.getSize());
        product.setColour(primary.getColour());
        product.setCostPrice(primary.getCostPrice());
        product.setSellingPrice(primary.getSellingPrice());
        product.setMinimumStockLevel(primary.getMinimumStockLevel());
        product.setReorderLevel(primary.getReorderLevel());
    }

    private ProductVariantForm toVariantForm(ProductVariant variant) {
        ProductVariantForm form = new ProductVariantForm();
        form.setId(variant.getId()); form.setVariantCode(variant.getVariantCode());
        form.setSizeSystem(variant.getSizeSystem()); form.setSizeValue(variant.getSizeValue());
        form.setSize(variant.getSize()); form.setColour(variant.getColour());
        form.setSku(variant.getSku()); form.setBarcode(variant.getBarcode()); form.setCostPrice(variant.getCostPrice());
        form.setSellingPrice(variant.getSellingPrice()); form.setMinimumStockLevel(variant.getMinimumStockLevel());
        form.setReorderLevel(variant.getReorderLevel()); form.setStorageLocation(variant.getStorageLocation());
        form.setStatus(variant.getStatus());
        return form;
    }

    private String generateSku(String code, String size, String colour, Set<String> reserved) {
        String base = (code + "-" + size + "-" + colour).toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "-").replaceAll("(^-|-$)", "");
        String candidate = base;
        int suffix = 2;
        while (variants.existsBySkuIgnoreCase(candidate) || reserved.contains(candidate.toLowerCase(Locale.ROOT))) candidate = base + "-" + suffix++;
        return candidate;
    }

    private String required(String value, String message) {
        String normalized = trimToNull(value);
        if (normalized == null) throw new IllegalArgumentException(message);
        return normalized;
    }

    private BigDecimal nonNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) throw new IllegalArgumentException(label + " cannot be negative");
        return value;
    }

    private BigDecimal positive(BigDecimal value, String label) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException(label + " must be greater than zero");
        }
        return value.stripTrailingZeros();
    }

    private String displaySize(SizeSystem system, BigDecimal value) {
        return system + " " + value.stripTrailingZeros().toPlainString();
    }

    private Integer nonNegative(Integer value, String label) {
        if (value == null || value < 0) throw new IllegalArgumentException(label + " cannot be negative");
        return value;
    }

    private String nextCode() {
        return products.findTopByProductCodeStartingWithOrderByProductCodeDesc("PRD-")
                .map(Product::getProductCode).map(this::increment).orElse("PRD-0001");
    }

    private String nextVariantCode(Set<String> reserved) {
        String candidate = variants.findTopByVariantCodeStartingWithOrderByVariantCodeDesc("VAR-")
                .map(ProductVariant::getVariantCode)
                .map(code -> increment(code, VARIANT_CODE, "VAR-", 6))
                .orElse("VAR-000001");
        while (reserved.contains(candidate)) {
            candidate = increment(candidate, VARIANT_CODE, "VAR-", 6);
        }
        return candidate;
    }

    private String increment(String current) {
        Matcher matcher = CODE.matcher(current == null ? "" : current.trim());
        return matcher.matches() ? String.format("PRD-%04d", Integer.parseInt(matcher.group(1)) + 1) : "PRD-0001";
    }

    private String increment(String current, Pattern pattern, String prefix, int width) {
        Matcher matcher = pattern.matcher(current == null ? "" : current.trim());
        return matcher.matches() ? prefix + String.format("%0" + width + "d", Integer.parseInt(matcher.group(1)) + 1)
                : prefix + String.format("%0" + width + "d", 1);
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
