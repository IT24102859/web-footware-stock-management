package com.example.webfootware.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

@Component
public class FeedbackSanitizingInterceptor implements HandlerInterceptor {

    private static final List<String> FEEDBACK_KEYS = List.of(
            "success", "successMessage", "error", "errorMessage",
            "warning", "warningMessage", "info", "infoMessage", "message");

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response,
                           Object handler, ModelAndView modelAndView) {
        if (modelAndView == null) {
            return;
        }
        Map<String, Object> model = modelAndView.getModel();
        for (String key : FEEDBACK_KEYS) {
            Object value = model.get(key);
            if (value instanceof String) {
                String fallback = key.toLowerCase().contains("success")
                        ? "The operation completed successfully."
                        : "We could not complete that action. Please try again.";
                model.put(key, FeedbackMessageSanitizer.sanitize(value, fallback));
            }
        }
    }
}
