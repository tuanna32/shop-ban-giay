package com.shoestore.service;

import com.shoestore.dto.request.CategoryRequest;
import com.shoestore.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CategoryService {
    Page<Category> findAll(String keyword, Pageable pageable);
    List<Category> findAllActive();
    Category findById(Long id);
    Category create(CategoryRequest request);
    Category update(Long id, CategoryRequest request);
    void softDelete(Long id);
    long countProductsByCategory(Long categoryId);
}
