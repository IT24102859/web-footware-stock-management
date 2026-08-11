package com.example.webfootware.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.http.HttpMethod;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, AuthenticationAuditHandler authenticationHandler, LogoutAuditHandler logoutHandler) throws Exception {
        http
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/", "/footware", "/login", "/feedback", "/error", "/access-denied", "/css/**", "/js/**", "/images/**", "/static/**", "/uploads/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/management/products/*/status", "/management/products/*/delete")
                    .hasRole("IT_TECHNICIAN")
                .requestMatchers(HttpMethod.POST, "/management/stocks/**")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR")
                .requestMatchers("/management/promotions/**")
                    .hasAnyRole("IT_TECHNICIAN", "MARKETING_EXECUTIVE", "SHOP_MANAGER")
                .requestMatchers(HttpMethod.POST, "/sales-assistant/sales/process")
                    .hasAnyRole("SALES_ASSISTANT", "IT_TECHNICIAN")
                .requestMatchers(HttpMethod.POST, "/sales-assistant/sales/returns")
                    .hasAnyRole("SALES_ASSISTANT", "SHOP_MANAGER", "IT_TECHNICIAN")
                .requestMatchers(HttpMethod.GET, "/sales-assistant/sales/**")
                    .hasAnyRole("SALES_ASSISTANT", "SHOP_MANAGER", "IT_TECHNICIAN")
                .requestMatchers("/reports/**")
                    .hasAnyRole("IT_TECHNICIAN", "ACCOUNTANT", "SHOP_MANAGER", "WAREHOUSE_SUPERVISOR", "SALES_ASSISTANT", "MARKETING_EXECUTIVE")
                .requestMatchers("/audit-logs/**").hasAnyAuthority("AUDIT_VIEW","ROLE_IT_TECHNICIAN")
                .requestMatchers(HttpMethod.POST, "/purchasing/*/receive")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR")
                .requestMatchers(HttpMethod.POST, "/purchasing/*/invoice", "/purchasing/invoices/*/payments")
                    .hasAnyRole("IT_TECHNICIAN", "ACCOUNTANT")
                .requestMatchers(HttpMethod.POST, "/purchasing", "/purchasing/*/transition")
                    .hasAnyRole("IT_TECHNICIAN", "SHOP_MANAGER")
                .requestMatchers("/purchasing/**")
                    .hasAnyRole("IT_TECHNICIAN", "SHOP_MANAGER", "WAREHOUSE_SUPERVISOR", "ACCOUNTANT")
                .requestMatchers(HttpMethod.POST, "/customers/*/loyalty", "/customers/*/status")
                    .hasAnyRole("IT_TECHNICIAN", "SHOP_MANAGER")
                .requestMatchers(HttpMethod.POST, "/customers/**")
                    .hasAnyRole("IT_TECHNICIAN", "SHOP_MANAGER", "SALES_ASSISTANT")
                .requestMatchers(HttpMethod.GET, "/customers/**")
                    .hasAnyRole("IT_TECHNICIAN", "SHOP_MANAGER", "SALES_ASSISTANT", "MARKETING_EXECUTIVE", "ACCOUNTANT")
                .requestMatchers(HttpMethod.GET, "/management/stocks/initial", "/management/stocks/*/add",
                        "/management/stocks/*/reduce", "/management/stocks/*/adjust",
                        "/management/stocks/*/damaged", "/management/stocks/*/restore-damaged")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR")
                .requestMatchers(HttpMethod.GET, "/management/stocks/**")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR", "SHOP_MANAGER", "SALES_ASSISTANT", "ACCOUNTANT")
                .requestMatchers(HttpMethod.POST, "/management/products/add", "/management/products/*/edit")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR")
                .requestMatchers(HttpMethod.GET, "/management/products/add", "/management/products/*/edit")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR")
                .requestMatchers(HttpMethod.GET, "/management/products/**")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR", "SHOP_MANAGER", "SALES_ASSISTANT", "ACCOUNTANT")
                .requestMatchers("/management/categories/**", "/management/brands/**")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR", "SHOP_MANAGER")
                .requestMatchers("/it-technician/**").hasRole("IT_TECHNICIAN")
                .requestMatchers("/warehouse-supervisor/**").hasRole("WAREHOUSE_SUPERVISOR")
                .requestMatchers("/sales-assistant/**").hasRole("SALES_ASSISTANT")
                .requestMatchers("/marketing-executive/**").hasRole("MARKETING_EXECUTIVE")
                .requestMatchers("/shop-manager/**").hasRole("SHOP_MANAGER")
                .requestMatchers("/accountant/**").hasRole("ACCOUNTANT")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(authenticationHandler)
                .failureHandler(authenticationHandler)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessHandler(logoutHandler)
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .exceptionHandling(exceptions -> exceptions.accessDeniedPage("/access-denied"))
            .sessionManagement(session -> session
                .invalidSessionUrl("/login?expired=true")
                .sessionFixation(fixation -> fixation.migrateSession())
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
            )
            .headers(headers -> headers
                .contentTypeOptions(content -> {})
                .frameOptions(frame -> frame.sameOrigin())
                .referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .permissionsPolicyHeader(policy -> policy.policy("camera=(), microphone=(), geolocation=()")));

        return http.build();
    }
}
