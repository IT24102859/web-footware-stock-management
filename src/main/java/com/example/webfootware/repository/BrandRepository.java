package com.example.webfootware.repository;

import com.example.webfootware.entity.Brand;
import com.example.webfootware.entity.BrandStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface BrandRepository extends JpaRepository<Brand, Long> {
    boolean existsByBrandNameIgnoreCase(String name);
    boolean existsByBrandNameIgnoreCaseAndIdNot(String name, Long id);
    boolean existsByBrandCodeIgnoreCase(String code);
    Optional<Brand> findTopByBrandCodeStartingWithOrderByBrandCodeDesc(String prefix);
    long countByStatus(BrandStatus status);
    List<Brand> findByStatusOrderByBrandNameAsc(BrandStatus status);

    @Query("select b from Brand b where (:status is null or b.status = :status) and " +
            "(:search is null or :search = '' or lower(b.brandName) like lower(concat('%', :search, '%')) " +
            "or lower(b.brandCode) like lower(concat('%', :search, '%')))")
    Page<Brand> search(@Param("search") String search, @Param("status") BrandStatus status, Pageable pageable);
}
