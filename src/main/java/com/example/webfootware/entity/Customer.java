package com.example.webfootware.entity;
import jakarta.persistence.*;import jakarta.validation.constraints.*;import lombok.Getter;import lombok.Setter;import java.time.*;import java.util.*;
@Entity @Table(name="customers") @Getter @Setter
public class Customer {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=20) private String customerCode;
 @NotBlank @Size(max=80) @Column(nullable=false,length=80) private String firstName;
 @NotBlank @Size(max=80) @Column(nullable=false,length=80) private String lastName;
 @NotBlank @Pattern(regexp="^[+0-9() .-]{7,25}$",message="Enter a valid phone number") @Column(nullable=false,unique=true,length=25) private String phone;
 @Email @Size(max=150) @Column(unique=true,length=150) private String email;
 private LocalDate dateOfBirth; @Enumerated(EnumType.STRING) private CustomerGender gender;
 @Size(max=200) private String addressLine1;@Size(max=200) private String addressLine2;@Size(max=100) private String city;@Size(max=20) private String postalCode;@Size(max=100) private String country;
 @Column(nullable=false) private Long loyaltyPoints=0L;@Enumerated(EnumType.STRING) @Column(nullable=false) private CustomerStatus status=CustomerStatus.ACTIVE;
 @Size(max=1000) @Column(length=1000) private String notes;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="created_by",nullable=false) private User createdBy;
 private LocalDateTime createdAt;private LocalDateTime updatedAt;
 @OneToMany(mappedBy="customer") private List<Sales> sales=new ArrayList<>();
 @PrePersist public void create(){createdAt=LocalDateTime.now();normalize();if(loyaltyPoints==null)loyaltyPoints=0L;}@PreUpdate public void update(){updatedAt=LocalDateTime.now();normalize();}
 private void normalize(){firstName=clean(firstName);lastName=clean(lastName);phone=clean(phone);email=email==null||email.isBlank()?null:email.trim().toLowerCase(Locale.ROOT);city=clean(city);country=clean(country);notes=notes==null?null:notes.trim();}
 private String clean(String s){return s==null?null:s.trim().replaceAll("\\s+"," ");}public String getFullName(){return (firstName+" "+lastName).trim();}
}
