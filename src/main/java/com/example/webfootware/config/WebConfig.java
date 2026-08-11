package com.example.webfootware.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import com.example.webfootware.security.BusinessAuditInterceptor;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final BusinessAuditInterceptor auditInterceptor;
    public WebConfig(BusinessAuditInterceptor auditInterceptor){this.auditInterceptor=auditInterceptor;}
    @Override public void addInterceptors(InterceptorRegistry registry){registry.addInterceptor(auditInterceptor).excludePathPatterns("/login","/logout","/css/**","/js/**","/images/**","/uploads/**");}
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploads = Path.of("uploads").toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(uploads);
    }
}
