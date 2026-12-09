package com.shoestore.dto.response;

import com.shoestore.enums.OrderStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderSummaryResponse {
    private Long id;
    private String orderCode;
    private String customerName;
    private String customerPhone;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private String createdByName;
    private int itemCount;
    private LocalDateTime createdAt;
}
