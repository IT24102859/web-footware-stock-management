package com.example.webfootware.controller;

import com.example.webfootware.dto.PromotionForm;
import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import com.example.webfootware.service.PromotionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

@Controller @RequestMapping("/management/promotions")
public class PromotionController {
    private final PromotionService service; private final ProductRepository products; private final CategoryRepository categories;
    private final BrandRepository brands; private final UserRepository users; private final PromotionRepository promotions; private final SalesRepository sales;
    public PromotionController(PromotionService s,ProductRepository p,CategoryRepository c,BrandRepository b,UserRepository u,PromotionRepository pr,SalesRepository sr){service=s;products=p;categories=c;brands=b;users=u;promotions=pr;sales=sr;}

    @GetMapping("/dashboard") public String dashboard(Model m){service.refreshStatuses();m.addAttribute("total",promotions.count());for(PromotionStatus s:PromotionStatus.values())m.addAttribute(s.name().toLowerCase()+"Count",promotions.countByStatus(s));m.addAttribute("activePromotions",service.validNow());return "promotion/dashboard";}
    @GetMapping public String list(Model m,@RequestParam(required=false)String search,@RequestParam(required=false)PromotionStatus status,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime fromDate,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime toDate,@RequestParam(defaultValue="0")int page){service.refreshStatuses();Page<Promotion> result=service.search(search,status,fromDate,toDate,PageRequest.of(Math.max(0,page),10,Sort.by(Sort.Direction.DESC,"createdAt")));m.addAttribute("promotionPage",result);m.addAttribute("promotions",result.getContent());m.addAttribute("statuses",PromotionStatus.values());m.addAttribute("search",search);m.addAttribute("status",status);m.addAttribute("fromDate",fromDate);m.addAttribute("toDate",toDate);return "promotion/list";}
    @GetMapping("/create") public String create(Model m){m.addAttribute("promotionForm",new PromotionForm());m.addAttribute("editing",false);options(m);return "promotion/form";}
    @PostMapping("/create") public String create(@Valid @ModelAttribute PromotionForm promotionForm,BindingResult b,Model m,Authentication a,RedirectAttributes r){if(b.hasErrors()){m.addAttribute("editing",false);options(m);return"promotion/form";}try{Promotion p=service.create(promotionForm,users.findByUsername(a.getName()).orElseThrow());r.addFlashAttribute("success","Promotion created successfully");return"redirect:/management/promotions/"+p.getId();}catch(RuntimeException e){b.reject("promotion",e.getMessage());m.addAttribute("editing",false);options(m);return"promotion/form";}}
    @GetMapping("/{id}") public String details(@PathVariable Long id,Model m){m.addAttribute("promotion",service.get(id));m.addAttribute("sales",sales.findByPromotionIdOrderBySaleDateDesc(id));return"promotion/details";}
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id,Model m){Promotion p=service.get(id);m.addAttribute("promotion",p);m.addAttribute("promotionForm",service.toForm(p));m.addAttribute("editing",true);options(m);return"promotion/form";}
    @PostMapping("/{id}/edit") public String edit(@PathVariable Long id,@Valid @ModelAttribute PromotionForm promotionForm,BindingResult b,Model m,RedirectAttributes r){if(b.hasErrors()){m.addAttribute("promotion",service.get(id));m.addAttribute("editing",true);options(m);return"promotion/form";}try{service.update(id,promotionForm);r.addFlashAttribute("success","Promotion updated successfully");return"redirect:/management/promotions/"+id;}catch(RuntimeException e){b.reject("promotion",e.getMessage());m.addAttribute("promotion",service.get(id));m.addAttribute("editing",true);options(m);return"promotion/form";}}
    @PostMapping("/{id}/status") public String status(@PathVariable Long id,@RequestParam PromotionStatus status,RedirectAttributes r){try{service.setStatus(id,status);r.addFlashAttribute("success","Promotion status updated");}catch(RuntimeException e){r.addFlashAttribute("error",e.getMessage());}return"redirect:/management/promotions/"+id;}
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id,RedirectAttributes r){try{service.delete(id);r.addFlashAttribute("success","Promotion deleted");}catch(RuntimeException e){r.addFlashAttribute("error",e.getMessage());}return"redirect:/management/promotions";}
    @GetMapping("/{id}/performance") public String performance(@PathVariable Long id,Model m){Promotion p=service.get(id);var rows=sales.findByPromotionIdOrderBySaleDateDesc(id);m.addAttribute("promotion",p);m.addAttribute("sales",rows);m.addAttribute("revenue",rows.stream().map(Sales::getFinalAmount).reduce(BigDecimal.ZERO,BigDecimal::add));m.addAttribute("discounts",rows.stream().map(Sales::getDiscountAmount).reduce(BigDecimal.ZERO,BigDecimal::add));return"promotion/performance";}
    private void options(Model m){m.addAttribute("products",products.findAll(Sort.by("productName")).stream().filter(x->!x.isDeleted()&&x.getStatus()==ProductStatus.ACTIVE).toList());m.addAttribute("categories",categories.findAll(Sort.by("categoryName")).stream().filter(x->x.getStatus()==CategoryStatus.ACTIVE).toList());m.addAttribute("brands",brands.findAll(Sort.by("brandName")).stream().filter(x->x.getStatus()==BrandStatus.ACTIVE).toList());m.addAttribute("types",PromotionType.values());m.addAttribute("statuses",Set.of(PromotionStatus.DRAFT,PromotionStatus.SCHEDULED,PromotionStatus.ACTIVE,PromotionStatus.DISABLED));}
}
