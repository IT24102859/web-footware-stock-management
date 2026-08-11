package com.example.webfootware.service;

import com.example.webfootware.entity.Role;
import com.example.webfootware.entity.User;
import com.example.webfootware.entity.Permission;
import com.example.webfootware.repository.PermissionRepository;
import com.example.webfootware.repository.RoleRepository;
import com.example.webfootware.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.*;

@Service
public class DataInitializationService implements CommandLineRunner {
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PermissionRepository permissionRepository;
    @Value("${app.security.initial-admin-password:}") private String initialAdminPassword;

    public DataInitializationService(RoleRepository roleRepository, UserRepository userRepository,
                                     PasswordEncoder passwordEncoder, PermissionRepository permissionRepository) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.permissionRepository = permissionRepository;
    }

    @Override
    public void run(String... args) {
        ensureRequiredRoles();
        ensurePermissions();
        ensureAdministrator();
    }

    private void ensurePermissions() {
        Map<String,Set<String>> mapping=new LinkedHashMap<>();
        mapping.put("IT_TECHNICIAN",Set.of("USER_VIEW","USER_CREATE","USER_EDIT","USER_DISABLE","ROLE_VIEW","ROLE_CREATE","ROLE_EDIT","ROLE_PERMISSION_MANAGE","SUPPLIER_VIEW","SUPPLIER_CREATE","SUPPLIER_EDIT","SUPPLIER_BLOCK","PRODUCT_VIEW","PRODUCT_CREATE","PRODUCT_EDIT","PRODUCT_DISCONTINUE","STOCK_VIEW","STOCK_ADJUST","STOCK_DAMAGE","PURCHASE_VIEW","PURCHASE_CREATE","PURCHASE_SUBMIT","PURCHASE_APPROVE","PURCHASE_REJECT","GRN_VIEW","GRN_RECEIVE","SALE_VIEW","SALE_CREATE","SALE_DISCOUNT","SALE_RETURN","SALE_REFUND","CUSTOMER_VIEW","CUSTOMER_CREATE","CUSTOMER_EDIT","LOYALTY_VIEW","LOYALTY_REDEEM","LOYALTY_ADJUST","PROMOTION_VIEW","PROMOTION_CREATE","PROMOTION_EDIT","PROMOTION_ACTIVATE","REPORT_VIEW","REPORT_FINANCIAL_VIEW","REPORT_EXPORT","AUDIT_VIEW","AUDIT_EXPORT","SETTINGS_VIEW","SETTINGS_EDIT"));
        mapping.put("SHOP_MANAGER",Set.of("SUPPLIER_VIEW","SUPPLIER_CREATE","SUPPLIER_EDIT","PRODUCT_VIEW","PRODUCT_CREATE","PRODUCT_EDIT","STOCK_VIEW","PURCHASE_VIEW","PURCHASE_CREATE","PURCHASE_SUBMIT","PURCHASE_APPROVE","PURCHASE_REJECT","SALE_VIEW","SALE_RETURN","SALE_REFUND","CUSTOMER_VIEW","CUSTOMER_CREATE","CUSTOMER_EDIT","LOYALTY_VIEW","LOYALTY_ADJUST","PROMOTION_VIEW","PROMOTION_CREATE","PROMOTION_EDIT","PROMOTION_ACTIVATE","REPORT_VIEW"));
        mapping.put("WAREHOUSE_SUPERVISOR",Set.of("SUPPLIER_VIEW","PRODUCT_VIEW","PRODUCT_CREATE","PRODUCT_EDIT","STOCK_VIEW","STOCK_ADJUST","STOCK_DAMAGE","PURCHASE_VIEW","GRN_VIEW","GRN_RECEIVE","REPORT_VIEW"));
        mapping.put("SALES_ASSISTANT",Set.of("PRODUCT_VIEW","STOCK_VIEW","SALE_VIEW","SALE_CREATE","SALE_RETURN","CUSTOMER_VIEW","CUSTOMER_CREATE","LOYALTY_VIEW","LOYALTY_REDEEM","REPORT_VIEW"));
        mapping.put("ACCOUNTANT",Set.of("PRODUCT_VIEW","STOCK_VIEW","PURCHASE_VIEW","SALE_VIEW","REPORT_VIEW","REPORT_FINANCIAL_VIEW","REPORT_EXPORT"));
        mapping.put("MARKETING_EXECUTIVE",Set.of("PRODUCT_VIEW","CUSTOMER_VIEW","PROMOTION_VIEW","PROMOTION_CREATE","PROMOTION_EDIT","PROMOTION_ACTIVATE","REPORT_VIEW"));
        mapping.values().stream().flatMap(Set::stream).distinct().forEach(name->permissionRepository.findByName(name).orElseGet(()->permissionRepository.save(new Permission(name,name.replace('_',' ')))));
        mapping.forEach((roleName,names)->roleRepository.findByName(roleName).ifPresent(role->{Set<Permission> permissions=new LinkedHashSet<>();names.forEach(name->permissionRepository.findByName(name).ifPresent(permissions::add));role.setPermissions(permissions);roleRepository.save(role);}));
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
        if (initialAdminPassword == null || initialAdminPassword.isBlank()) return;
        Role role = roleRepository.findByName("IT_TECHNICIAN")
                .orElseThrow(() -> new IllegalStateException("Required IT Technician role is missing"));
        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode(initialAdminPassword));
        admin.setFirstName("System");
        admin.setLastName("Administrator");
        admin.setEmail("admin@footware.com");
        admin.setPhone("1234567890");
        admin.setRole(role);
        admin.setEnabled(true);
        userRepository.save(admin);
    }
}
