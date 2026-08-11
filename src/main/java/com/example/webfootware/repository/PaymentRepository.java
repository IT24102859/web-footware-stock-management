package com.example.webfootware.repository;
import com.example.webfootware.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PaymentRepository extends JpaRepository<Payment,Long> {
    boolean existsBySaleIdAndType(Long saleId, com.example.webfootware.entity.PaymentType type);
}
