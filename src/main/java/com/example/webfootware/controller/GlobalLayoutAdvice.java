package com.example.webfootware.controller;

import com.example.webfootware.entity.User;
import com.example.webfootware.entity.BusinessSettings;
import com.example.webfootware.service.BusinessSettingsService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalLayoutAdvice {
    private final BusinessSettingsService settingsService;
    public GlobalLayoutAdvice(BusinessSettingsService settingsService){this.settingsService=settingsService;}

    @ModelAttribute("businessSettings") public BusinessSettings businessSettings(){return settingsService.getCurrentSettings();}

    @ModelAttribute("layoutUser")
    public User layoutUser(Authentication authentication) {
        return authentication != null && authentication.getPrincipal() instanceof User user ? user : null;
    }

    @ModelAttribute("layoutRole")
    public String layoutRole(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities().isEmpty()) {
            return "";
        }
        return authentication.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
    }
}
