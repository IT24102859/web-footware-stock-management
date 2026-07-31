package com.example.webfootware.controller;

import com.example.webfootware.entity.Role;
import com.example.webfootware.entity.Supplier;
import com.example.webfootware.entity.User;
import com.example.webfootware.repository.RoleRepository;
import com.example.webfootware.repository.SupplierRepository;
import com.example.webfootware.repository.UserRepository;
import com.example.webfootware.repository.CategoryRepository;
import com.example.webfootware.repository.BrandRepository;
import com.example.webfootware.repository.ProductRepository;
import com.example.webfootware.security.SecurityConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/it-technician")
public class ITTechnicianController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SecurityConfig securityConfig;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<User> users = userRepository.findAll();
        List<Role> roles = roleRepository.findAll();
        List<Supplier> suppliers = supplierRepository.findAll();
        model.addAttribute("users", users);
        model.addAttribute("roles", roles);
        model.addAttribute("suppliers", suppliers);
        model.addAttribute("categoryCount", categoryRepository.count());
        model.addAttribute("brandCount", brandRepository.count());
        model.addAttribute("productCount", productRepository.countByDeletedFalse());
        return "it-technician/dashboard";
    }

    @GetMapping("/users")
    public String users(Model model) {
        List<User> users = userRepository.findAll();
        List<Role> roles = roleRepository.findAll();
        model.addAttribute("users", users);
        model.addAttribute("roles", roles);
        model.addAttribute("user", new User());
        return "it-technician/users";
    }

    @PostMapping("/users/add")
    public String addUser(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        try {
            if (userRepository.existsByUsername(user.getUsername())) {
                redirectAttributes.addFlashAttribute("error", "Username already exists");
                return "redirect:/it-technician/users";
            }
            if (userRepository.existsByEmail(user.getEmail())) {
                redirectAttributes.addFlashAttribute("error", "Email already exists");
                return "redirect:/it-technician/users";
            }
            
            user.setPassword(securityConfig.passwordEncoder().encode(user.getPassword()));
            userRepository.save(user);
            redirectAttributes.addFlashAttribute("success", "User added successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error adding user: " + e.getMessage());
        }
        return "redirect:/it-technician/users";
    }

    @PostMapping("/users/update")
    public String updateUser(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        try {
            User existingUser = userRepository.findById(user.getId()).orElse(null);
            if (existingUser != null) {
                existingUser.setFirstName(user.getFirstName());
                existingUser.setLastName(user.getLastName());
                existingUser.setEmail(user.getEmail());
                existingUser.setPhone(user.getPhone());
                existingUser.setRole(user.getRole());
                existingUser.setEnabled(user.isEnabled());
                
                if (user.getPassword() != null && !user.getPassword().isEmpty()) {
                    existingUser.setPassword(securityConfig.passwordEncoder().encode(user.getPassword()));
                }
                
                userRepository.save(existingUser);
                redirectAttributes.addFlashAttribute("success", "User updated successfully");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating user: " + e.getMessage());
        }
        return "redirect:/it-technician/users";
    }

    @PostMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "User deleted successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting user: " + e.getMessage());
        }
        return "redirect:/it-technician/users";
    }

    @GetMapping("/roles")
    public String roles(Model model) {
        List<Role> roles = roleRepository.findAll();
        model.addAttribute("roles", roles);
        model.addAttribute("role", new Role());
        return "it-technician/roles";
    }

    @PostMapping("/roles/add")
    public String addRole(@ModelAttribute Role role, RedirectAttributes redirectAttributes) {
        try {
            if (roleRepository.existsByName(role.getName())) {
                redirectAttributes.addFlashAttribute("error", "Role already exists");
                return "redirect:/it-technician/roles";
            }
            roleRepository.save(role);
            redirectAttributes.addFlashAttribute("success", "Role added successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error adding role: " + e.getMessage());
        }
        return "redirect:/it-technician/roles";
    }

    @PostMapping("/roles/update")
    public String updateRole(@ModelAttribute Role role, RedirectAttributes redirectAttributes) {
        try {
            Role existingRole = roleRepository.findById(role.getId()).orElse(null);
            if (existingRole != null) {
                existingRole.setName(role.getName());
                existingRole.setDescription(role.getDescription());
                roleRepository.save(existingRole);
                redirectAttributes.addFlashAttribute("success", "Role updated successfully");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error updating role: " + e.getMessage());
        }
        return "redirect:/it-technician/roles";
    }

    @PostMapping("/roles/delete/{id}")
    public String deleteRole(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            roleRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "Role deleted successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting role: " + e.getMessage());
        }
        return "redirect:/it-technician/roles";
    }
}
