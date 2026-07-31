package com.example.webfootware.service;

import com.example.webfootware.entity.Brand;
import com.example.webfootware.entity.BrandStatus;
import com.example.webfootware.repository.BrandRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional
public class BrandService {
    private static final Pattern CODE_PATTERN = Pattern.compile("BRD-(\\d+)");
    private static final Set<String> LOGO_TYPES = Set.of("image/png", "image/jpeg", "image/webp", "image/gif");
    private final BrandRepository repository;
    private final CatalogReferenceService referenceService;
    private final Path logoDirectory = Path.of("uploads", "brands").toAbsolutePath().normalize();

    public BrandService(BrandRepository repository, CatalogReferenceService referenceService) {
        this.repository = repository;
        this.referenceService = referenceService;
    }

    @Transactional(readOnly = true)
    public Page<Brand> search(String search, BrandStatus status, Pageable pageable) {
        return repository.search(search == null ? null : search.trim(), status, pageable);
    }

    @Transactional(readOnly = true)
    public Brand get(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Brand not found"));
    }

    public synchronized Brand create(Brand brand, MultipartFile logo) {
        String name = normalizeName(brand.getBrandName());
        if (repository.existsByBrandNameIgnoreCase(name)) throw new IllegalArgumentException("A brand with this name already exists");
        brand.setBrandName(name);
        brand.setBrandCode(nextCode());
        brand.setStatus(brand.getStatus() == null ? BrandStatus.ACTIVE : brand.getStatus());
        brand.setLogoPath(storeLogo(logo));
        try {
            return repository.saveAndFlush(brand);
        } catch (DataIntegrityViolationException ex) {
            deleteLogoQuietly(brand.getLogoPath());
            throw new IllegalArgumentException("Brand name or code already exists");
        }
    }

    public Brand update(Long id, Brand changes, MultipartFile logo) {
        Brand brand = get(id);
        String name = normalizeName(changes.getBrandName());
        if (repository.existsByBrandNameIgnoreCaseAndIdNot(name, id)) throw new IllegalArgumentException("A brand with this name already exists");
        brand.setBrandName(name);
        brand.setDescription(changes.getDescription());
        brand.setCountryOfOrigin(changes.getCountryOfOrigin());
        brand.setStatus(changes.getStatus() == null ? brand.getStatus() : changes.getStatus());
        if (logo != null && !logo.isEmpty()) {
            String previous = brand.getLogoPath();
            brand.setLogoPath(storeLogo(logo));
            deleteLogoQuietly(previous);
        }
        return repository.save(brand);
    }

    public Brand setStatus(Long id, BrandStatus status) {
        Brand brand = get(id);
        brand.setStatus(status);
        return repository.save(brand);
    }

    public void delete(Long id) {
        Brand brand = get(id);
        if (referenceService.brandHasProducts(id)) throw new IllegalStateException("Brand cannot be deleted because products are linked to it");
        repository.delete(brand);
        deleteLogoQuietly(brand.getLogoPath());
    }

    @Transactional(readOnly = true)
    public long count() { return repository.count(); }
    @Transactional(readOnly = true)
    public long count(BrandStatus status) { return repository.countByStatus(status); }

    private String storeLogo(MultipartFile file) {
        if (file == null || file.isEmpty()) return null;
        if (!LOGO_TYPES.contains(file.getContentType())) throw new IllegalArgumentException("Logo must be a PNG, JPG, WEBP, or GIF image");
        if (file.getSize() > 5 * 1024 * 1024) throw new IllegalArgumentException("Logo must not exceed 5 MB");
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = original.contains(".") ? original.substring(original.lastIndexOf('.')).toLowerCase() : ".img";
        String filename = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(logoDirectory);
            Files.copy(file.getInputStream(), logoDirectory.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/brands/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store brand logo", ex);
        }
    }

    private void deleteLogoQuietly(String path) {
        if (path == null || !path.startsWith("/uploads/brands/")) return;
        try { Files.deleteIfExists(logoDirectory.resolve(Path.of(path).getFileName())); } catch (IOException ignored) { }
    }

    private String nextCode() {
        return repository.findTopByBrandCodeStartingWithOrderByBrandCodeDesc("BRD-")
                .map(Brand::getBrandCode).map(this::increment).orElse("BRD-0001");
    }

    private String increment(String code) {
        Matcher matcher = CODE_PATTERN.matcher(code == null ? "" : code);
        return matcher.matches() ? String.format("BRD-%04d", Integer.parseInt(matcher.group(1)) + 1) : "BRD-0001";
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Brand name is required");
        return name.trim();
    }
}
