package com.example.webfootware.controller;

import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/marketing-executive")
public class MarketingExecutiveController {

    @Autowired
    private PromotionRepository promotionRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private CustomerFeedbackRepository feedbackRepository;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        try {
            LocalDate today = LocalDate.now();
            System.out.println("Marketing Dashboard - Looking for active promotions on: " + today);
            
            // Get all promotions first to debug
            List<Promotion> allPromotions = promotionRepository.findAll();
            System.out.println("Marketing Dashboard - Total promotions in database: " + allPromotions.size());
            
            for (Promotion p : allPromotions) {
                System.out.println("Marketing Dashboard - Promotion: " + p.getPromotionName() + 
                    " | Active: " + p.isActive() + 
                    " | Start: " + p.getStartDate() + 
                    " | End: " + p.getEndDate() + 
                    " | Currently Active: " + p.isCurrentlyActive());
            }
            
            // Try multiple methods to get active promotions
            List<Promotion> activePromotions = promotionRepository.findActivePromotions(today);
            System.out.println("Marketing Dashboard - Found " + activePromotions.size() + " active promotions (with usage limit)");
            
            List<Promotion> activePromotionsIgnoreUsage = promotionRepository.findActivePromotionsIgnoreUsage(today);
            System.out.println("Marketing Dashboard - Found " + activePromotionsIgnoreUsage.size() + " active promotions (ignoring usage)");
            
            List<Promotion> allActivePromotions = promotionRepository.findAllActivePromotions();
            System.out.println("Marketing Dashboard - Found " + allActivePromotions.size() + " all active promotions");
            
            // Use the method that returns the most results
            List<Promotion> ongoingPromotions = activePromotions;
            if (activePromotionsIgnoreUsage.size() > activePromotions.size()) {
                ongoingPromotions = activePromotionsIgnoreUsage;
                System.out.println("Marketing Dashboard - Using promotions that ignore usage limit");
            }
            
            // If still no promotions, show all promotions for debugging
            if (ongoingPromotions.isEmpty() && !allPromotions.isEmpty()) {
                System.out.println("Marketing Dashboard - No active promotions found, showing all promotions for debugging");
                ongoingPromotions = allPromotions;
            }
            
            List<CustomerFeedback> recentFeedback = feedbackRepository.findAllByOrderByCreatedAtDesc();
            List<CustomerFeedback> unreadFeedback = feedbackRepository.findByReadFalse();
            
            model.addAttribute("ongoingPromotions", ongoingPromotions);
            model.addAttribute("recentFeedback", recentFeedback);
            model.addAttribute("unreadFeedback", unreadFeedback);
            model.addAttribute("unreadCount", unreadFeedback.size());
            
            return "marketing-executive/dashboard";
        } catch (Exception e) {
            System.out.println("Marketing Dashboard - Error loading dashboard: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("ongoingPromotions", new java.util.ArrayList<>());
            model.addAttribute("recentFeedback", new java.util.ArrayList<>());
            model.addAttribute("unreadFeedback", new java.util.ArrayList<>());
            model.addAttribute("unreadCount", 0);
            return "marketing-executive/dashboard";
        }
    }

    @GetMapping("/promotions")
    public String promotions(Model model) {
        try {
            List<Promotion> allPromotions = promotionRepository.findAll();
            System.out.println("Marketing Promotions Page - Total promotions: " + allPromotions.size());
            
            for (Promotion p : allPromotions) {
                System.out.println("Marketing Promotions Page - Promotion: " + p.getPromotionName() + 
                    " | Active: " + p.isActive() + 
                    " | Start: " + p.getStartDate() + 
                    " | End: " + p.getEndDate() + 
                    " | Currently Active: " + p.isCurrentlyActive() +
                    " | Used: " + p.getUsedQuantity() + "/" + p.getMaxQuantity());
            }
            
            model.addAttribute("promotions", allPromotions);
            return "marketing-executive/promotions";
        } catch (Exception e) {
            System.out.println("Marketing Promotions Page - Error: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("promotions", new java.util.ArrayList<>());
            return "marketing-executive/promotions";
        }
    }

    @GetMapping("/promotions/add")
    public String addPromotionForm(Model model) {
        List<Stock> allStocks = stockRepository.findAll();
        model.addAttribute("promotion", new Promotion());
        model.addAttribute("allStocks", allStocks);
        return "marketing-executive/add-promotion";
    }

    @PostMapping("/promotions/add")
    public String addPromotion(@ModelAttribute Promotion promotion,
                              @RequestParam(required = false) List<Long> stockIds,
                              RedirectAttributes redirectAttributes) {
        try {
            // Generate promotion ID
            String promotionId = "PROMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            promotion.setPromotionId(promotionId);
            
            // Validate dates
            if (promotion.getStartDate().isBefore(LocalDate.now())) {
                redirectAttributes.addFlashAttribute("error", "Start date cannot be in the past");
                return "redirect:/marketing-executive/promotions/add";
            }
            
            if (promotion.getEndDate().isBefore(promotion.getStartDate())) {
                redirectAttributes.addFlashAttribute("error", "End date cannot be before start date");
                return "redirect:/marketing-executive/promotions/add";
            }
            
            // Validate percentage
            if (promotion.getDiscountPercentage().doubleValue() > 100 || promotion.getDiscountPercentage().doubleValue() < 0) {
                redirectAttributes.addFlashAttribute("error", "Discount percentage must be between 0 and 100");
                return "redirect:/marketing-executive/promotions/add";
            }
            
            // Set applicable stocks
            if (stockIds != null && !stockIds.isEmpty()) {
                List<Stock> applicableStocks = stockRepository.findAllById(stockIds);
                promotion.setApplicableStocks(applicableStocks);
            }
            
            promotionRepository.save(promotion);
            redirectAttributes.addFlashAttribute("success", "Promotion added successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error adding promotion: " + e.getMessage());
        }
        return "redirect:/marketing-executive/promotions";
    }

    @GetMapping("/promotions/edit/{id}")
    public String editPromotionForm(@PathVariable Long id, Model model) {
        Promotion promotion = promotionRepository.findById(id).orElse(null);
        if (promotion == null) {
            return "redirect:/marketing-executive/promotions";
        }
        List<Stock> allStocks = stockRepository.findAll();
        model.addAttribute("promotion", promotion);
        model.addAttribute("allStocks", allStocks);
        return "marketing-executive/edit-promotion";
    }

    @PostMapping("/promotions/update")
    public String updatePromotion(@ModelAttribute Promotion promotion,
                                 @RequestParam(required = false) List<Long> stockIds,
                                 RedirectAttributes redirectAttributes) {
        try {
            Promotion existingPromotion = promotionRepository.findById(promotion.getId()).orElse(null);
            if (existingPromotion != null) {
                existingPromotion.setPromotionName(promotion.getPromotionName());
                existingPromotion.setDescription(promotion.getDescription());
                existingPromotion.setDiscountPercentage(promotion.getDiscountPercentage());
                existingPromotion.setStartDate(promotion.getStartDate());
                existingPromotion.setEndDate(promotion.getEndDate());
                existingPromotion.setMaxQuantity(promotion.getMaxQuantity());
                existingPromotion.setActive(promotion.isActive());
                
                // Set applicable stocks
                if (stockIds != null && !stockIds.isEmpty()) {
                    List<Stock> applicableStocks = stockRepository.findAllById(stockIds);
                    existingPromotion.setApplicableStocks(applicableStocks);
                }
                
                promotionRepository.save(existingPromotion);
                redirectAttributes.addFlashAttribute("success", "Promotion updated successfully");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating promotion: " + e.getMessage());
        }
        return "redirect:/marketing-executive/promotions";
    }

    @PostMapping("/promotions/delete/{id}")
    public String deletePromotion(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            promotionRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "Promotion deleted successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting promotion: " + e.getMessage());
        }
        return "redirect:/marketing-executive/promotions";
    }

    @GetMapping("/feedback")
    public String feedback(Model model) {
        List<CustomerFeedback> allFeedback = feedbackRepository.findAllByOrderByCreatedAtDesc();
        model.addAttribute("feedback", allFeedback);
        return "marketing-executive/feedback";
    }

    @PostMapping("/feedback/read/{id}")
    public String markFeedbackAsRead(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            CustomerFeedback feedback = feedbackRepository.findById(id).orElse(null);
            if (feedback != null) {
                feedback.setRead(true);
                feedbackRepository.save(feedback);
                redirectAttributes.addFlashAttribute("success", "Feedback marked as read");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating feedback: " + e.getMessage());
        }
        return "redirect:/marketing-executive/feedback";
    }

    @PostMapping("/feedback/respond/{id}")
    public String respondToFeedback(@PathVariable Long id, 
                                  @RequestParam String response,
                                  RedirectAttributes redirectAttributes) {
        try {
            CustomerFeedback feedback = feedbackRepository.findById(id).orElse(null);
            if (feedback != null) {
                feedback.setResponse(response);
                feedback.setRespondedAt(LocalDate.now().atStartOfDay());
                feedback.setRead(true);
                feedbackRepository.save(feedback);
                redirectAttributes.addFlashAttribute("success", "Response added successfully");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error adding response: " + e.getMessage());
        }
        return "redirect:/marketing-executive/feedback";
    }
    
    @GetMapping("/debug/promotions")
    public String debugPromotions(Model model) {
        try {
            List<Promotion> allPromotions = promotionRepository.findAll();
            System.out.println("Debug - Total promotions in database: " + allPromotions.size());
            
            for (Promotion p : allPromotions) {
                System.out.println("Debug - Promotion: " + p.getPromotionName() + 
                    " | ID: " + p.getId() +
                    " | Active: " + p.isActive() + 
                    " | Start: " + p.getStartDate() + 
                    " | End: " + p.getEndDate() + 
                    " | Currently Active: " + p.isCurrentlyActive() +
                    " | Used: " + p.getUsedQuantity() + "/" + p.getMaxQuantity());
            }
            
            model.addAttribute("allPromotions", allPromotions);
            return "marketing-executive/debug-promotions";
        } catch (Exception e) {
            System.out.println("Debug - Error: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("allPromotions", new java.util.ArrayList<>());
            return "marketing-executive/debug-promotions";
        }
    }
}
