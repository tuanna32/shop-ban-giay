package com.shoestore.service.impl;

import com.shoestore.dto.request.CategoryRequest;
import com.shoestore.entity.Category;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.CategoryRepository;
import com.shoestore.repository.ProductRepository;
import com.shoestore.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<Category> findAll(String keyword, Pageable pageable) {
        if (StringUtils.hasText(keyword)) {
            return categoryRepository.findByIsDeletedFalseAndNameContainingIgnoreCase(keyword.trim(), pageable);
        }
        return categoryRepository.findByIsDeletedFalse(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> findAllActive() {
        return categoryRepository.findAllByIsDeletedFalseOrderByNameAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public Category findById(Long id) {
        return categoryRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục ID: " + id));
    }

    @Override
    @Transactional
    public Category create(CategoryRequest request) {
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIsDeletedFalse(name)) {
            throw new BusinessException("Tên danh mục '" + name + "' đã tồn tại.");
        }
        Category category = Category.builder()
                .name(name)
                .description(request.getDescription())
                .build();
        return categoryRepository.save(category);
    }

    @Override
    @Transactional
    public Category update(Long id, CategoryRequest request) {
        Category category = findById(id);
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNotAndIsDeletedFalse(name, id)) {
            throw new BusinessException("Tên danh mục '" + name + "' đã tồn tại.");
        }
        category.setName(name);
        category.setDescription(request.getDescription());
        return categoryRepository.save(category);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Category category = findById(id);
        long activeProducts = productRepository.countByCategoryIdAndIsDeletedFalse(id);
        if (activeProducts > 0) {
            throw new BusinessException("Không thể xóa danh mục '" + category.getName() + "' vì đang có " + activeProducts + " sản phẩm.");
        }
        category.setIsDeleted(true);
        categoryRepository.save(category);
    }

    @Override
    @Transactional(readOnly = true)
    public long countProductsByCategory(Long categoryId) {
        return productRepository.countByCategoryIdAndIsDeletedFalse(categoryId);
    }
}
