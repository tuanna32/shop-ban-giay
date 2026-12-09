package com.shoestore.controller.api;

import com.shoestore.dto.request.OrderRequest;
import com.shoestore.dto.response.OrderDetailResponse;
import com.shoestore.dto.response.OrderSummaryResponse;
import com.shoestore.enums.OrderStatus;
import com.shoestore.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderApiController {

    private final OrderService orderService;

    @GetMapping
    public Page<OrderSummaryResponse> listOrders(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return orderService.findAll(keyword, status, pageable);
    }

    @GetMapping("/{id}")
    public OrderDetailResponse getOrderDetail(@PathVariable Long id) {
        return orderService.getDetail(id);
    }

    @PostMapping
    public ResponseEntity<?> createOrder(@Valid @RequestBody OrderRequest request,
                                       Authentication authentication) {
        Long id = orderService.create(request, authentication.getName());
        OrderDetailResponse detail = orderService.getDetail(id);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", detail.getId());
        body.put("orderCode", detail.getOrderCode());
        body.put("totalAmount", detail.getTotalAmount());
        body.put("message", "Tạo đơn hàng thành công!");
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PutMapping("/{id}")
    public Map<String, String> updateCustomerInfo(@PathVariable Long id,
                                                  @Valid @RequestBody OrderRequest request) {
        orderService.updateCustomerInfo(id, request);
        return Map.of("message", "Cập nhật thông tin khách hàng thành công!");
    }

    @PatchMapping("/{id}/status")
    public Map<String, String> updateStatus(@PathVariable Long id,
                                            @RequestBody Map<String, String> body) {
        OrderStatus newStatus = OrderStatus.valueOf(body.get("status"));
        orderService.updateStatus(id, newStatus);
        return Map.of("message", "Cập nhật trạng thái đơn hàng thành công!");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> deleteOrder(@PathVariable Long id) {
        orderService.softDelete(id);
        return Map.of("message", "Đã xóa mềm đơn hàng thành công!");
    }
}