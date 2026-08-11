package com.example.webfootware.repository;
import com.example.webfootware.entity.SupplierPayment;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface SupplierPaymentRepository extends JpaRepository<SupplierPayment,Long>{Optional<SupplierPayment> findTopByPaymentReferenceStartingWithOrderByPaymentReferenceDesc(String prefix);boolean existsByReferenceNumberIgnoreCase(String reference);List<SupplierPayment> findTop20ByOrderByPaymentDateDesc();}
