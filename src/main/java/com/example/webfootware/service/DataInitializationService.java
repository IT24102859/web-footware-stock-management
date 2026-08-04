package com.example.webfootware.service;

import com.example.webfootware.entity.Role;
import com.example.webfootware.entity.User;
import com.example.webfootware.repository.RoleRepository;
import com.example.webfootware.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class DataInitializationService implements CommandLineRunner {
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializationService(RoleRepository roleRepository, UserRepository userRepository,
                                     PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        ensureRequiredRoles();
        ensureAdministrator();
    }

    private void ensureRequiredRoles() {
        Map<String, String> requiredRoles = new LinkedHashMap<>();
        requiredRoles.put("IT_TECHNICIAN", "IT Technician - Manages users and roles");
        requiredRoles.put("WAREHOUSE_SUPERVISOR", "Warehouse Supervisor - Manages stock and inventory");
        requiredRoles.put("SALES_ASSISTANT", "Sales Assistant - Processes sales transactions");
        requiredRoles.put("MARKETING_EXECUTIVE", "Marketing Executive - Manages promotions and customer feedback");
        requiredRoles.put("SHOP_MANAGER", "Shop Manager - Manages suppliers and purchases");
        requiredRoles.put("ACCOUNTANT", "Accountant - Generates financial reports");

        requiredRoles.forEach((name, description) -> roleRepository.findByName(name).orElseGet(() -> {
            Role role = new Role();
            role.setName(name);
            role.setDescription(description);
            return roleRepository.save(role);
        }));
    }

    private void ensureAdministrator() {
        if (userRepository.findByUsername("admin").isPresent()) return;
        Role role = roleRepository.findByName("IT_TECHNICIAN")
                .orElseThrow(() -> new IllegalStateException("Required IT Technician role is missing"));
        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setFirstName("System");
        admin.setLastName("Administrator");
        admin.setEmail("admin@footware.com");
        admin.setPhone("1234567890");
        admin.setRole(role);
        admin.setEnabled(true);
        userRepository.save(admin);
    }
}
