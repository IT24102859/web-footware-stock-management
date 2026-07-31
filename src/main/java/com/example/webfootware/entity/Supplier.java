package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;
import java.util.List;
import java.math.BigDecimal;

@Entity
@Table(name = "suppliers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Supplier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String supplierId;

    @Column(unique = true)
    private String supplierCode;
    
    @Column(nullable = false)
    private String supplierName;

    @NotBlank(message = "Business name is required")
    @Column
    private String businessName;
    
    @Column
    private String contactPerson;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Column(nullable = false)
    private String email;
    
    @Column(nullable = false)
    private String phone;

    @NotBlank(message = "Phone number is required")
    @Column
    private String phoneNumber;

    @Column
    private String secondaryPhoneNumber;
    
    @Column(length = 500)
    private String address;
    
    @Column
    private String city;
    
    @Column
    private String state;
    
    @Column
    private String zipCode;
    
    @Column
    private String country;
    
    @Column(length = 1000)
    private String notes;

    @Column
    private String businessRegistrationNumber;

    @Column(length = 500)
    private String paymentTerms;

    @Column(length = 1000)
    private String bankDetails;

    @Column
    private String bankName;

    @Column
    private String bankAccountNumber;

    @Column(length = 1000)
    private String productsSupplied;

    @Column(precision = 10, scale = 2)
    private BigDecimal currentBalance = BigDecimal.ZERO;
    
    @Column(nullable = false)
    private boolean active = true;

    @Enumerated(EnumType.STRING)
    @Column
    private SupplierStatus status = SupplierStatus.ACTIVE;

    @Column
    private Boolean deleted = false;
    
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @Column
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "supplier", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Purchase> purchases;

    @PrePersist
    @PreUpdate
    public void syncCompatibilityFields() {
        if (supplierCode == null || supplierCode.isBlank()) {
            supplierCode = supplierId;
        }
        if (supplierId == null || supplierId.isBlank()) {
            supplierId = supplierCode;
        }
        if (businessName == null || businessName.isBlank()) {
            businessName = supplierName;
        }
        if (supplierName == null || supplierName.isBlank()) {
            supplierName = businessName;
        }
        if (phoneNumber == null || phoneNumber.isBlank()) {
            phoneNumber = phone;
        }
        if (phone == null || phone.isBlank()) {
            phone = phoneNumber;
        }
        if (status == null) {
            status = active ? SupplierStatus.ACTIVE : SupplierStatus.INACTIVE;
        }
        if (deleted == null) {
            deleted = false;
        }
        active = status == SupplierStatus.ACTIVE;
    }

    public boolean isDeleted() {
        return Boolean.TRUE.equals(deleted);
    }
}
