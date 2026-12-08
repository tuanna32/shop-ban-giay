package com.shoestore.service.impl;

import com.shoestore.dto.request.BrandRequest;
import com.shoestore.entity.Brand;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.BrandRepository;
import com.shoestore.repository.ProductRepository;
import com.shoestore.service.BrandService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BrandServiceImpl implements BrandService {

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<Brand> findAll(String keyword, Pageable pageable) {
        if (StringUtils.hasText(keyword)) {
            return brandRepository.findByIsDeletedFalseAndNameContainingIgnoreCase(keyword.trim(), pageable);
        }
        return brandRepository.findByIsDeletedFalse(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Brand> findAllActive() {
        return brandRepository.findAllByIsDeletedFalseOrderByNameAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public Brand findById(Long id) {
        return brandRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hãng giày ID: " + id));
    }

    @Override
    @Transactional
    public Brand create(BrandRequest request) {
        String name = request.getName().trim();
        if (brandRepository.existsByNameIgnoreCaseAndIsDeletedFalse(name)) {
            throw new BusinessException("Tên hãng '" + name + "' đã tồn tại.");
        }
        Brand brand = Brand.builder()
                .name(name)
                .description(request.getDescription())
                .logoUrl(request.getLogoUrl())
                .build();
        return brandRepository.save(brand);
    }

    @Override
    @Transactional
    public Brand update(Long id, BrandRequest request) {
        Brand brand = findById(id);
        String name = request.getName().trim();
        if (brandRepository.existsByNameIgnoreCaseAndIdNotAndIsDeletedFalse(name, id)) {
            throw new BusinessException("Tên hãng '" + name + "' đã tồn tại.");
        }
        brand.setName(name);
        brand.setDescription(request.getDescription());
        brand.setLogoUrl(request.getLogoUrl());
        return brandRepository.save(brand);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Brand brand = findById(id);
        long activeProducts = productRepository.countByBrandIdAndIsDeletedFalse(id);
        if (activeProducts > 0) {
            throw new BusinessException("Không thể xóa hãng '" + brand.getName() + "' vì đang có " + activeProducts + " sản phẩm thuộc hãng này.");
        }
        brand.setIsDeleted(true);
        brandRepository.save(brand);
    }

    @Override
    @Transactional(readOnly = true)
    public long countProductsByBrand(Long brandId) {
        return productRepository.countByBrandIdAndIsDeletedFalse(brandId);
    }
}
