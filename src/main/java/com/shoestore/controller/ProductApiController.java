package com.shoestore.controller;

import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.dto.request.ProductRequest;
import com.shoestore.dto.request.ProductVariantRequest;
import com.shoestore.dto.response.ProductDetailResponse;
import com.shoestore.dto.response.ProductSummaryResponse;
import com.shoestore.service.BrandService;
import com.shoestore.service.CategoryService;
import com.shoestore.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST API đầy đủ cho quản lý Sản phẩm, Biến thể & Bộ lọc (phục vụ Frontend độc lập & Postman).
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductApiController {

    private final ProductService productService;
    private final BrandService brandService;
    private final CategoryService categoryService;

    @GetMapping
    public Page<ProductSummaryResponse> searchProducts(ProductFilterRequest filter) {
        return productService.searchAndFilter(filter);
    }

    @GetMapping("/filters")
    public Map<String, Object> getFilterMetadata() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("sizes", productService.getAvailableSizes());
        res.put("colors", productService.getAvailableColors());
        res.put("brands", brandService.findAllActive().stream()
                .map(b -> Map.of("id", b.getId(), "name", b.getName()))
                .toList());
        res.put("categories", categoryService.findAllActive().stream()
                .map(c -> Map.of("id", c.getId(), "name", c.getName()))
                .toList());
        return res;
    }

    @GetMapping("/variants/available")
    public List<Map<String, Object>> getAvailableVariants() {
        return productService.getAvailableVariantsForOrder().stream()
                .map(v -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", v.getId());
                    m.put("variantSku", v.getVariantSku());
                    m.put("productId", v.getProduct().getId());
                    m.put("productName", v.getProduct().getName());
                    m.put("productSku", v.getProduct().getSku());
                    m.put("size", v.getSize());
                    m.put("color", v.getColor());
                    m.put("stockQuantity", v.getStockQuantity());
                    m.put("price", v.getPrice());
                    return m;
                })
                .toList();
    }

    @GetMapping("/{id}")
    public ProductDetailResponse getProductDetail(@PathVariable Long id) {
        return productService.getDetail(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createProduct(@Valid @RequestBody ProductRequest request) {
        Long id = productService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", id, "message", "Thêm sản phẩm thành công!"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        productService.update(id, request);
        return Map.of("message", "Cập nhật sản phẩm thành công!");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> deleteProduct(@PathVariable Long id) {
        productService.softDelete(id);
        return Map.of("message", "Đã xóa mềm sản phẩm thành công!");
    }

    @PostMapping("/{id}/variants")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> addVariant(@PathVariable Long id,
                                                          @Valid @RequestBody ProductVariantRequest request) {
        productService.addVariant(id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Thêm biến thể thành công!"));
    }

    @PutMapping("/variants/{variantId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> updateVariant(@PathVariable Long variantId,
                                             @Valid @RequestBody ProductVariantRequest request) {
        productService.updateVariant(variantId, request);
        return Map.of("message", "Cập nhật biến thể thành công!");
    }

    @DeleteMapping("/variants/{variantId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> deleteVariant(@PathVariable Long variantId) {
        productService.softDeleteVariant(variantId);
        return Map.of("message", "Đã xóa mềm biến thể thành công!");
    }
}
