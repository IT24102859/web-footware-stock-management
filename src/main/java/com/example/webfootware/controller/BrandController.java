package com.example.webfootware.controller;

import com.example.webfootware.entity.Brand;
import com.example.webfootware.entity.BrandStatus;
import com.example.webfootware.service.BrandService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

@Controller
@RequestMapping("/management/brands")
public class BrandController {
    private static final Set<String> SORT_FIELDS = Set.of("brandCode", "brandName", "countryOfOrigin", "status", "createdAt", "updatedAt");
    private final BrandService service;

    public BrandController(BrandService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model, @RequestParam(required = false) String search,
                       @RequestParam(required = false) BrandStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "brandName") String sort,
                       @RequestParam(defaultValue = "asc") String direction) {
        sort = SORT_FIELDS.contains(sort) ? sort : "brandName";
        direction = "desc".equalsIgnoreCase(direction) ? "desc" : "asc";
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 5), 50),
                Sort.by(Sort.Direction.fromString(direction), sort));
        Page<Brand> result = service.search(search, status, pageable);
        model.addAttribute("brandPage", result);
        model.addAttribute("brands", result.getContent());
        model.addAttribute("totalCount", service.count());
        model.addAttribute("activeCount", service.count(BrandStatus.ACTIVE));
        model.addAttribute("inactiveCount", service.count(BrandStatus.INACTIVE));
        model.addAttribute("statuses", BrandStatus.values());
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        return "brand/list";
    }

    @GetMapping("/add")
    public String add(Model model) {
        model.addAttribute("brand", new Brand());
        model.addAttribute("statuses", BrandStatus.values());
        return "brand/add";
    }

    @PostMapping("/add")
    public String create(@Valid @ModelAttribute Brand brand, BindingResult binding,
                         @RequestParam(required = false) MultipartFile logo, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) return formError(model, "brand/add");
        try {
            Brand saved = service.create(brand, logo);
            redirect.addFlashAttribute("success", "Brand created successfully. Brand Code: " + saved.getBrandCode());
            return "redirect:/management/brands";
        } catch (RuntimeException ex) {
            binding.reject("brand.create", ex.getMessage());
            return formError(model, "brand/add");
        }
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("brand", service.get(id));
            return "brand/details";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/management/brands";
        }
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("brand", service.get(id));
            model.addAttribute("statuses", BrandStatus.values());
            return "brand/edit";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/management/brands";
        }
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute Brand brand, BindingResult binding,
                         @RequestParam(required = false) MultipartFile logo, Model model, RedirectAttributes redirect) {
        brand.setId(id);
        if (binding.hasErrors()) return formError(model, "brand/edit");
        try {
            service.update(id, brand, logo);
            redirect.addFlashAttribute("success", "Brand updated successfully");
            return "redirect:/management/brands/" + id;
        } catch (RuntimeException ex) {
            binding.reject("brand.update", ex.getMessage());
            return formError(model, "brand/edit");
        }
    }

    @PostMapping("/{id}/status")
    public String status(@PathVariable Long id, @RequestParam BrandStatus status, RedirectAttributes redirect) {
        try {
            service.setStatus(id, status);
            redirect.addFlashAttribute("success", "Brand status changed to " + status);
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/management/brands";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            service.delete(id);
            redirect.addFlashAttribute("success", "Brand deleted successfully");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/management/brands";
    }

    private String formError(Model model, String view) {
        model.addAttribute("statuses", BrandStatus.values());
        return view;
    }
}
