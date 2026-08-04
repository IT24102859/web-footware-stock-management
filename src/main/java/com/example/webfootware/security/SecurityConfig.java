package com.example.webfootware.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/", "/footware", "/login", "/feedback", "/css/**", "/js/**", "/images/**", "/static/**", "/uploads/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/management/products/*/status", "/management/products/*/delete")
                    .hasRole("IT_TECHNICIAN")
                .requestMatchers(HttpMethod.POST, "/management/stocks/**")
                    .hasAnyRole("IT_TECHNICIAN", "WAREHOUSE_SUPERVISOR")
                .requestMatchers("/management/promotions/**")
                    .hasAnyRole("IT_TECHNICIAN", "MARKETING_EXECUTIVE", "SHOP_MANAGER")
                .requestMatchers("/reports/**")
                    .hasAnyRole("IT_TECHNICIAN", "ACCOUNTANT", "SHOP_MANAGER", "WAREHOUSE_SUPERVISOR", "SALES_ASSISTANT")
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
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .sessionManagement(session -> session
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
            )
            .csrf(csrf -> csrf.disable());

        return http.build();
    }
}
