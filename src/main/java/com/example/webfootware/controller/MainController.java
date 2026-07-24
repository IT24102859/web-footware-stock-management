package com.example.webfootware.controller;

import com.example.webfootware.entity.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MainController {

    @GetMapping("/")
    public String home() {
        return "redirect:/footware";
    }

    @GetMapping("/footware")
    public String footware() {
        return "footware";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        User user = (User) authentication.getPrincipal();
        String role = user.getRole().getName().toUpperCase();

        switch (role) {
            case "IT_TECHNICIAN":
                return "redirect:/it-technician/dashboard";
            case "WAREHOUSE_SUPERVISOR":
                return "redirect:/warehouse-supervisor/dashboard";
            case "SALES_ASSISTANT":
                return "redirect:/sales-assistant/dashboard";
            case "MARKETING_EXECUTIVE":
                return "redirect:/marketing-executive/dashboard";
            case "SHOP_MANAGER":
                return "redirect:/shop-manager/dashboard";
            case "ACCOUNTANT":
                return "redirect:/accountant/dashboard";
            default:
                return "redirect:/login";
        }
    }
}


