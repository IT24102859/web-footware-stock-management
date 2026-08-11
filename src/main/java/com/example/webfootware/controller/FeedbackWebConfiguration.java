package com.example.webfootware.controller;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class FeedbackWebConfiguration implements WebMvcConfigurer {

    private final FeedbackSanitizingInterceptor feedbackInterceptor;

    public FeedbackWebConfiguration(FeedbackSanitizingInterceptor feedbackInterceptor) {
        this.feedbackInterceptor = feedbackInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(feedbackInterceptor);
    }
}
