package com.example.webfootware.controller;

import com.example.webfootware.entity.Category;
import com.example.webfootware.entity.CategoryStatus;
import com.example.webfootware.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

@Controller
@RequestMapping("/management/categories")
public class CategoryController {
    private static final Set<String> SORT_FIELDS = Set.of("categoryCode", "categoryName", "status", "createdAt", "updatedAt");
    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model, @RequestParam(required = false) String search,
                       @RequestParam(required = false) CategoryStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "categoryName") String sort,
                       @RequestParam(defaultValue = "asc") String direction) {
        sort = SORT_FIELDS.contains(sort) ? sort : "categoryName";
        direction = "desc".equalsIgnoreCase(direction) ? "desc" : "asc";
        int safeSize = Math.min(Math.max(size, 5), 50);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize,
                Sort.by(Sort.Direction.fromString(direction), sort));
        Page<Category> result = service.search(search, status, pageable);
        model.addAttribute("categoryPage", result);
        model.addAttribute("categories", result.getContent());
        model.addAttribute("totalCount", service.count());
        model.addAttribute("activeCount", service.count(CategoryStatus.ACTIVE));
        model.addAttribute("inactiveCount", service.count(CategoryStatus.INACTIVE));
        model.addAttribute("statuses", CategoryStatus.values());
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        return "category/list";
    }

    @GetMapping("/add")
    public String add(Model model) {
        model.addAttribute("category", new Category());
        model.addAttribute("statuses", CategoryStatus.values());
        return "category/add";
    }

    @PostMapping("/add")
    public String create(@Valid @ModelAttribute Category category, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("statuses", CategoryStatus.values());
            return "category/add";
        }
        try {
            Category saved = service.create(category);
            redirect.addFlashAttribute("success", "Category created successfully. Category Code: " + saved.getCategoryCode());
            return "redirect:/management/categories";
        } catch (IllegalArgumentException ex) {
            binding.reject("category.create", ex.getMessage());
            model.addAttribute("statuses", CategoryStatus.values());
            return "category/add";
        }
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("category", service.get(id));
            return "category/details";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/management/categories";
        }
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("category", service.get(id));
            model.addAttribute("statuses", CategoryStatus.values());
            return "category/edit";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/management/categories";
        }
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute Category category, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            category.setId(id);
            model.addAttribute("statuses", CategoryStatus.values());
            return "category/edit";
        }
        try {
            service.update(id, category);
            redirect.addFlashAttribute("success", "Category updated successfully");
            return "redirect:/management/categories/" + id;
        } catch (IllegalArgumentException ex) {
            binding.reject("category.update", ex.getMessage());
            category.setId(id);
            model.addAttribute("statuses", CategoryStatus.values());
            return "category/edit";
        }
    }

    @PostMapping("/{id}/status")
    public String status(@PathVariable Long id, @RequestParam CategoryStatus status, RedirectAttributes redirect) {
        try {
            service.setStatus(id, status);
            redirect.addFlashAttribute("success", "Category status changed to " + status);
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/management/categories";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            service.delete(id);
            redirect.addFlashAttribute("success", "Category deleted successfully");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/management/categories";
    }
}
