package com.example.webfootware.controller;

import com.example.webfootware.entity.CustomerFeedback;
import com.example.webfootware.repository.CustomerFeedbackRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class FeedbackController {

    @Autowired
    private CustomerFeedbackRepository feedbackRepository;

    @GetMapping("/feedback")
    public String feedbackForm(Model model) {
        model.addAttribute("feedback", new CustomerFeedback());
        return "feedback-form";
    }

    @PostMapping("/feedback/submit")
    public String submitFeedback(@ModelAttribute CustomerFeedback feedback, RedirectAttributes redirectAttributes) {
        try {
            feedbackRepository.save(feedback);
            redirectAttributes.addFlashAttribute("success", "Thank you for your feedback! We appreciate your input.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Sorry, there was an error submitting your feedback. Please try again.");
        }
        return "redirect:/feedback";
    }
}





