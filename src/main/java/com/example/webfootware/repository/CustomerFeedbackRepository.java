package com.example.webfootware.repository;

import com.example.webfootware.entity.CustomerFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerFeedbackRepository extends JpaRepository<CustomerFeedback, Long> {
    List<CustomerFeedback> findByReadFalse();
    List<CustomerFeedback> findAllByOrderByCreatedAtDesc();
}
