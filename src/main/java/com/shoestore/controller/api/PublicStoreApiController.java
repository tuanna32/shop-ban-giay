package com.shoestore.controller.api;

import com.shoestore.dto.request.OrderRequest;
import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.dto.response.CustomerOrderResponse;
import com.shoestore.dto.response.OrderDetailResponse;
import com.shoestore.dto.response.ProductDetailResponse;
import com.shoestore.dto.response.ProductSummaryResponse;
import com.shoestore.security.CustomUserDetails;
import com.shoestore.service.BrandService;
import com.shoestore.service.CategoryService;
import com.shoestore.service.OrderService;
import com.shoestore.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * REST API phục vụ Trang Khách Hàng (ShoeStore Shop) cho người dùng đã đăng nhập:
 * Xem danh mục, tìm kiếm/lọc giày, xem chi tiết biến thể và đặt mua hàng trực tuyến.
 */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicStoreApiController {

    private final ProductService productService;
    private final BrandService brandService;
    private final CategoryService categoryService;
    private final OrderService orderService;

    @GetMapping("/products")
    public Page<ProductSummaryResponse> listProducts(ProductFilterRequest filter) {
        if (filter == null) {
            filter = new ProductFilterRequest();
        }
        if (filter.getPageSize() <= 0) {
            filter.setPageSize(12);
        }
        return productService.searchAndFilter(filter);
    }

    @GetMapping("/products/{id}")
    public ProductDetailResponse getProductDetail(@PathVariable Long id) {
        return productService.getDetail(id);
    }

    @GetMapping("/filters")
    public Map<String, Object> getStoreFilters() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("categories", categoryService.findAllActive().stream()
                .map(c -> Map.of("id", c.getId(), "name", c.getName()))
                .toList());
        res.put("brands", brandService.findAllActive().stream()
                .map(b -> Map.of("id", b.getId(), "name", b.getName()))
                .toList());
        res.put("sizes", productService.getAvailableSizes());
        res.put("colors", productService.getAvailableColors());
        return res;
    }

    @GetMapping("/orders/mine")
    public Page<CustomerOrderResponse> customerHistory(@AuthenticationPrincipal CustomUserDetails customer,
                                                       @RequestParam(defaultValue = "0") int page) {
        return orderService.findCustomerHistory(customer.getId(), page);
    }

    @PostMapping("/orders")
    public ResponseEntity<Map<String, Object>> checkout(@Valid @RequestBody OrderRequest request,
                                                        Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        Long orderId = orderService.create(request, username);
        OrderDetailResponse detail = orderService.getDetail(orderId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", detail.getId());
        body.put("orderCode", detail.getOrderCode());
        body.put("totalAmount", detail.getTotalAmount());
        body.put("status", detail.getStatus());
        body.put("message", "Đặt hàng thành công! Mã đơn của bạn là " + detail.getOrderCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
}
