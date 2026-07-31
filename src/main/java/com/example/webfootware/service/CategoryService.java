package com.example.webfootware.service;

import com.example.webfootware.entity.Category;
import com.example.webfootware.entity.CategoryStatus;
import com.example.webfootware.repository.CategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional
public class CategoryService {
    private static final Pattern CODE_PATTERN = Pattern.compile("CAT-(\\d+)");
    private final CategoryRepository repository;
    private final CatalogReferenceService referenceService;

    public CategoryService(CategoryRepository repository, CatalogReferenceService referenceService) {
        this.repository = repository;
        this.referenceService = referenceService;
    }

    @Transactional(readOnly = true)
    public Page<Category> search(String search, CategoryStatus status, Pageable pageable) {
        return repository.search(normalizeSearch(search), status, pageable);
    }

    @Transactional(readOnly = true)
    public Category get(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Category not found"));
    }

    public synchronized Category create(Category category) {
        String name = normalizeName(category.getCategoryName());
        if (repository.existsByCategoryNameIgnoreCase(name)) {
            throw new IllegalArgumentException("A category with this name already exists");
        }
        category.setCategoryName(name);
        category.setCategoryCode(nextCode());
        category.setStatus(category.getStatus() == null ? CategoryStatus.ACTIVE : category.getStatus());
        try {
            return repository.saveAndFlush(category);
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException("Category name or code already exists");
        }
    }

    public Category update(Long id, Category changes) {
        Category category = get(id);
        String name = normalizeName(changes.getCategoryName());
        if (repository.existsByCategoryNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException("A category with this name already exists");
        }
        category.setCategoryName(name);
        category.setDescription(changes.getDescription());
        category.setStatus(changes.getStatus() == null ? category.getStatus() : changes.getStatus());
        return repository.save(category);
    }

    public Category setStatus(Long id, CategoryStatus status) {
        Category category = get(id);
        category.setStatus(status);
        return repository.save(category);
    }

    public void delete(Long id) {
        Category category = get(id);
        if (referenceService.categoryHasProducts(id)) {
            throw new IllegalStateException("Category cannot be deleted because products are linked to it");
        }
        repository.delete(category);
    }

    @Transactional(readOnly = true)
    public long count() { return repository.count(); }
    @Transactional(readOnly = true)
    public long count(CategoryStatus status) { return repository.countByStatus(status); }

    private String nextCode() {
        return repository.findTopByCategoryCodeStartingWithOrderByCategoryCodeDesc("CAT-")
                .map(Category::getCategoryCode).map(this::increment).orElse("CAT-0001");
    }

    private String increment(String code) {
        Matcher matcher = CODE_PATTERN.matcher(code == null ? "" : code);
        return matcher.matches() ? String.format("CAT-%04d", Integer.parseInt(matcher.group(1)) + 1) : "CAT-0001";
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Category name is required");
        return name.trim();
    }

    private String normalizeSearch(String search) {
        return search == null ? null : search.trim();
    }
}
