package com.shoestore.service;

import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.dto.request.ProductRequest;
import com.shoestore.dto.request.ProductVariantRequest;
import com.shoestore.dto.response.ProductDetailResponse;
import com.shoestore.dto.response.ProductSummaryResponse;
import com.shoestore.entity.ProductVariant;
import org.springframework.data.domain.Page;

import java.util.List;

public interface ProductService {
    Page<ProductSummaryResponse> searchAndFilter(ProductFilterRequest filter);
    ProductDetailResponse getDetail(Long id);
    ProductRequest getForEdit(Long id);
    Long create(ProductRequest request);
    void update(Long id, ProductRequest request);
    void softDelete(Long id);

    // Quản lý biến thể (Size, Màu sắc, Tồn kho, Giá)
    void addVariant(Long productId, ProductVariantRequest request);
    ProductVariantRequest getVariantForEdit(Long variantId);
    void updateVariant(Long variantId, ProductVariantRequest request);
    void softDeleteVariant(Long variantId);

    // Dữ liệu cho bộ lọc & tạo đơn hàng
    List<String> getAvailableSizes();
    List<String> getAvailableColors();
    List<ProductVariant> getAvailableVariantsForOrder();
}
