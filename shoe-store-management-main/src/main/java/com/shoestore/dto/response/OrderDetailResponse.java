package com.shoestore.dto.response;

import com.shoestore.enums.OrderStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class OrderDetailResponse {
    private Long id;
    private String orderCode;
    private String customerName;
    private String customerPhone;
    private String shippingAddress;
    private String note;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private String createdByName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<OrderItemResponse> items;
}
