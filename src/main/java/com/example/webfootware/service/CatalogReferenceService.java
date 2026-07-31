package com.example.webfootware.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class CatalogReferenceService {
    private final JdbcTemplate jdbcTemplate;

    public CatalogReferenceService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean categoryHasProducts(Long categoryId) {
        return hasProducts("category_id", categoryId);
    }

    public boolean brandHasProducts(Long brandId) {
        return hasProducts("brand_id", brandId);
    }

    private boolean hasProducts(String column, Long id) {
        Integer columns = jdbcTemplate.queryForObject(
                "select count(*) from INFORMATION_SCHEMA.COLUMNS where TABLE_NAME = 'products' and COLUMN_NAME = ?",
                Integer.class, column);
        if (columns == null || columns == 0) {
            return false;
        }
        Long references = jdbcTemplate.queryForObject(
                "select count(*) from products where " + column + " = ?", Long.class, id);
        return references != null && references > 0;
    }
}
