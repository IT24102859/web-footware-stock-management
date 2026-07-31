package com.example.webfootware.repository;

import com.example.webfootware.entity.Supplier;
import com.example.webfootware.entity.SupplierStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findByActiveTrue();
    @Query("select s from Supplier s where s.status = :status and (s.deleted is null or s.deleted = false) order by coalesce(s.businessName,s.supplierName)")
    List<Supplier> findAvailableByStatus(@Param("status") SupplierStatus status);
    List<Supplier> findBySupplierNameContainingIgnoreCase(String name);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
    boolean existsBySupplierCode(String supplierCode);
    boolean existsBySupplierCodeAndIdNot(String supplierCode, Long id);
    Optional<Supplier> findTopBySupplierCodeStartingWithOrderBySupplierCodeDesc(String prefix);

    @Query("SELECT s FROM Supplier s WHERE (s.deleted IS NULL OR s.deleted = false) AND (LOWER(COALESCE(s.businessName, s.supplierName)) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(COALESCE(s.supplierCode, s.supplierId)) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(COALESCE(s.contactPerson, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.email) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(COALESCE(s.phoneNumber, s.phone)) LIKE LOWER(CONCAT('%', :search, '%')))")
    List<Supplier> searchSuppliers(@Param("search") String search);

    @Query("SELECT s FROM Supplier s WHERE (s.deleted IS NULL OR s.deleted = false) AND (:status IS NULL OR s.status = :status) AND (:search IS NULL OR :search = '' OR LOWER(COALESCE(s.businessName, s.supplierName)) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(COALESCE(s.supplierCode, s.supplierId)) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(COALESCE(s.contactPerson, '')) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Supplier> findSuppliersPage(@Param("search") String search, @Param("status") SupplierStatus status, Pageable pageable);
}

