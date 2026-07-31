package com.example.webfootware.repository;

import com.example.webfootware.entity.Category;
import com.example.webfootware.entity.CategoryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByCategoryNameIgnoreCase(String name);
    boolean existsByCategoryNameIgnoreCaseAndIdNot(String name, Long id);
    boolean existsByCategoryCodeIgnoreCase(String code);
    Optional<Category> findTopByCategoryCodeStartingWithOrderByCategoryCodeDesc(String prefix);
    long countByStatus(CategoryStatus status);
    List<Category> findByStatusOrderByCategoryNameAsc(CategoryStatus status);

    @Query("select c from Category c where (:status is null or c.status = :status) and " +
            "(:search is null or :search = '' or lower(c.categoryName) like lower(concat('%', :search, '%')) " +
            "or lower(c.categoryCode) like lower(concat('%', :search, '%')))")
    Page<Category> search(@Param("search") String search, @Param("status") CategoryStatus status, Pageable pageable);
}
