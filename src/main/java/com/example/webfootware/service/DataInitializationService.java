package com.example.webfootware.service;

import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class DataInitializationService implements CommandLineRunner {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PromotionRepository promotionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        initializeRoles();
        initializeUsers();
        initializeStock();
        initializeSuppliers();
        initializePromotions();
    }

    private void initializeRoles() {
        if (roleRepository.count() == 0) {
            // Create default roles
            Role itTechnician = new Role();
            itTechnician.setName("IT_TECHNICIAN");
            itTechnician.setDescription("IT Technician - Manages users and roles");
            roleRepository.save(itTechnician);

            Role warehouseSupervisor = new Role();
            warehouseSupervisor.setName("WAREHOUSE_SUPERVISOR");
            warehouseSupervisor.setDescription("Warehouse Supervisor - Manages stock and inventory");
            roleRepository.save(warehouseSupervisor);

            Role salesAssistant = new Role();
            salesAssistant.setName("SALES_ASSISTANT");
            salesAssistant.setDescription("Sales Assistant - Processes sales transactions");
            roleRepository.save(salesAssistant);

            Role marketingExecutive = new Role();
            marketingExecutive.setName("MARKETING_EXECUTIVE");
            marketingExecutive.setDescription("Marketing Executive - Manages promotions and customer feedback");
            roleRepository.save(marketingExecutive);

            Role shopManager = new Role();
            shopManager.setName("SHOP_MANAGER");
            shopManager.setDescription("Shop Manager - Manages suppliers and purchases");
            roleRepository.save(shopManager);

            Role accountant = new Role();
            accountant.setName("ACCOUNTANT");
            accountant.setDescription("Accountant - Generates financial reports");
            roleRepository.save(accountant);
        }
    }

    private void initializeUsers() {
        if (userRepository.count() == 0) {
            // Create default admin user
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setFirstName("System");
            admin.setLastName("Administrator");
            admin.setEmail("admin@footware.com");
            admin.setPhone("1234567890");
            admin.setRole(roleRepository.findByName("IT_TECHNICIAN").orElse(null));
            admin.setEnabled(true);
            userRepository.save(admin);

            // Create sample users for each role
            createSampleUser("warehouse1", "Warehouse", "Supervisor", "warehouse@footware.com", "WAREHOUSE_SUPERVISOR");
            createSampleUser("sales1", "Sales", "Assistant", "sales@footware.com", "SALES_ASSISTANT");
            createSampleUser("marketing1", "Marketing", "Executive", "marketing@footware.com", "MARKETING_EXECUTIVE");
            createSampleUser("manager1", "Shop", "Manager", "manager@footware.com", "SHOP_MANAGER");
            createSampleUser("accountant1", "Accountant", "User", "accountant@footware.com", "ACCOUNTANT");
        }
    }

    private void createSampleUser(String username, String firstName, String lastName, String email, String roleName) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("password123"));
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPhone("1234567890");
        user.setRole(roleRepository.findByName(roleName).orElse(null));
        user.setEnabled(true);
        userRepository.save(user);
    }

    private void initializeStock() {
        if (stockRepository.count() == 0) {
            // Create sample stock items with image URLs
            createStockItemWithImage("FLP001", "Comfort Flip Flops", Stock.ItemType.FLIP_FLOPS, Stock.Gender.MEN, 50, 15.99, "https://images.unsplash.com/photo-1543163521-1bf539c55dd2?w=300&h=300&fit=crop");
            createStockItemWithImage("FLP002", "Beach Flip Flops", Stock.ItemType.FLIP_FLOPS, Stock.Gender.WOMEN, 30, 12.99, "https://images.unsplash.com/photo-1543163521-1bf539c55dd2?w=300&h=300&fit=crop");
            createStockItemWithImage("SLP001", "Cozy Slippers", Stock.ItemType.SLIPPERS, Stock.Gender.MEN, 25, 25.99, "https://images.unsplash.com/photo-1549298916-b41d501d3772?w=300&h=300&fit=crop");
            createStockItemWithImage("SLP002", "Warm Slippers", Stock.ItemType.SLIPPERS, Stock.Gender.WOMEN, 20, 22.99, "https://images.unsplash.com/photo-1549298916-b41d501d3772?w=300&h=300&fit=crop");
            createStockItemWithImage("SHO001", "Running Shoes", Stock.ItemType.SHOES, Stock.Gender.MEN, 40, 89.99, "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=300&h=300&fit=crop");
            createStockItemWithImage("SHO002", "Casual Shoes", Stock.ItemType.SHOES, Stock.Gender.WOMEN, 35, 79.99, "https://images.unsplash.com/photo-1549298916-b41d501d3772?w=300&h=300&fit=crop");
            createStockItemWithImage("SAN001", "Summer Sandals", Stock.ItemType.SANDALS, Stock.Gender.MEN, 15, 35.99, "https://images.unsplash.com/photo-1543163521-1bf539c55dd2?w=300&h=300&fit=crop");
            createStockItemWithImage("SAN002", "Elegant Sandals", Stock.ItemType.SANDALS, Stock.Gender.WOMEN, 10, 45.99, "https://images.unsplash.com/photo-1543163521-1bf539c55dd2?w=300&h=300&fit=crop");
            
            // Create some low stock items
            createStockItemWithImage("FLP003", "Limited Flip Flops", Stock.ItemType.FLIP_FLOPS, Stock.Gender.MEN, 5, 19.99, "https://images.unsplash.com/photo-1543163521-1bf539c55dd2?w=300&h=300&fit=crop");
            createStockItemWithImage("SLP003", "Premium Slippers", Stock.ItemType.SLIPPERS, Stock.Gender.WOMEN, 3, 35.99, "https://images.unsplash.com/photo-1549298916-b41d501d3772?w=300&h=300&fit=crop");
            createStockItemWithImage("SHO003", "Sports Shoes", Stock.ItemType.SHOES, Stock.Gender.MEN, 2, 129.99, "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=300&h=300&fit=crop");
            
            // Create some out of stock items
            createStockItemWithImage("SAN003", "Designer Sandals", Stock.ItemType.SANDALS, Stock.Gender.WOMEN, 0, 65.99, "https://images.unsplash.com/photo-1543163521-1bf539c55dd2?w=300&h=300&fit=crop");
            createStockItemWithImage("SHO004", "Formal Shoes", Stock.ItemType.SHOES, Stock.Gender.MEN, 0, 95.99, "https://images.unsplash.com/photo-1549298916-b41d501d3772?w=300&h=300&fit=crop");
        }
    }

    private void initializeSuppliers() {
        if (supplierRepository.count() == 0) {
            // Create sample suppliers
            createSupplier("SUP-ABC12345", "ABC Footwear Ltd", "John Smith", "john@abcfootwear.com", "555-0101", 
                         "123 Main St", "New York", "NY", "10001", "USA", "Premium footwear supplier");
            
            createSupplier("SUP-XYZ67890", "XYZ Shoes Inc", "Sarah Johnson", "sarah@xyzshoes.com", "555-0202", 
                         "456 Oak Ave", "Los Angeles", "CA", "90210", "USA", "Casual and sports shoes");
            
            createSupplier("SUP-DEF54321", "DEF Sandals Co", "Mike Brown", "mike@defsandals.com", "555-0303", 
                         "789 Pine St", "Miami", "FL", "33101", "USA", "Summer footwear specialist");
            
            createSupplier("SUP-GHI98765", "GHI Slippers Ltd", "Lisa Davis", "lisa@ghislippers.com", "555-0404", 
                         "321 Elm St", "Chicago", "IL", "60601", "USA", "Comfort footwear supplier");
        }
    }

    private void createStockItem(String itemId, String itemName, Stock.ItemType type, Stock.Gender gender, 
                                int quantity, double price) {
        Stock stock = new Stock();
        stock.setItemId(itemId);
        stock.setItemName(itemName);
        stock.setType(type);
        stock.setGender(gender);
        stock.setQuantity(quantity);
        stock.setPrice(java.math.BigDecimal.valueOf(price));
        stock.setLowStockThreshold(10);
        stockRepository.save(stock);
    }

    private void createStockItemWithImage(String itemId, String itemName, Stock.ItemType type, Stock.Gender gender, 
                                         int quantity, double price, String imagePath) {
        Stock stock = new Stock();
        stock.setItemId(itemId);
        stock.setItemName(itemName);
        stock.setType(type);
        stock.setGender(gender);
        stock.setQuantity(quantity);
        stock.setPrice(java.math.BigDecimal.valueOf(price));
        stock.setLowStockThreshold(10);
        stock.setImagePath(imagePath);
        stockRepository.save(stock);
    }

    private void createSupplier(String supplierId, String supplierName, String contactPerson, String email, 
                              String phone, String address, String city, String state, String zipCode, 
                              String country, String notes) {
        Supplier supplier = new Supplier();
        supplier.setSupplierId(supplierId);
        supplier.setSupplierName(supplierName);
        supplier.setContactPerson(contactPerson);
        supplier.setEmail(email);
        supplier.setPhone(phone);
        supplier.setAddress(address);
        supplier.setCity(city);
        supplier.setState(state);
        supplier.setZipCode(zipCode);
        supplier.setCountry(country);
        supplier.setNotes(notes);
        supplier.setActive(true);
        supplierRepository.save(supplier);
    }

    private void initializePromotions() {
        if (promotionRepository.count() == 0) {
            // Create sample promotions
            createPromotion("PROMO-001", "Summer Sale", "Get 20% off on all summer footwear", 
                           java.math.BigDecimal.valueOf(20.0), 
                           java.time.LocalDate.now(), 
                           java.time.LocalDate.now().plusDays(30), 
                           100);

            createPromotion("PROMO-002", "Weekend Special", "15% discount on all items this weekend", 
                           java.math.BigDecimal.valueOf(15.0), 
                           java.time.LocalDate.now(), 
                           java.time.LocalDate.now().plusDays(7), 
                           50);

            createPromotion("PROMO-003", "New Customer Offer", "25% off for new customers", 
                           java.math.BigDecimal.valueOf(25.0), 
                           java.time.LocalDate.now(), 
                           java.time.LocalDate.now().plusDays(14), 
                           200);
        }
    }

    private void createPromotion(String promotionId, String promotionName, String description,
                               java.math.BigDecimal discountPercentage, java.time.LocalDate startDate,
                               java.time.LocalDate endDate, Integer maxQuantity) {
        Promotion promotion = new Promotion();
        promotion.setPromotionId(promotionId);
        promotion.setPromotionName(promotionName);
        promotion.setDescription(description);
        promotion.setDiscountPercentage(discountPercentage);
        promotion.setStartDate(startDate);
        promotion.setEndDate(endDate);
        promotion.setMaxQuantity(maxQuantity);
        promotion.setUsedQuantity(0);
        promotion.setActive(true);
        promotionRepository.save(promotion);
    }
}
