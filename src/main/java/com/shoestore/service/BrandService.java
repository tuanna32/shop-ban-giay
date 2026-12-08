package com.shoestore.service;

import com.shoestore.dto.request.BrandRequest;
import com.shoestore.entity.Brand;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BrandService {
    Page<Brand> findAll(String keyword, Pageable pageable);
    List<Brand> findAllActive();
    Brand findById(Long id);
    Brand create(BrandRequest request);
    Brand update(Long id, BrandRequest request);
    void softDelete(Long id);
    long countProductsByBrand(Long brandId);
}
