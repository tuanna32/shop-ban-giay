package com.shoestore.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.shoestore.enums.OrderStatus;

public record CustomerOrderResponse(String orderCode, OrderStatus status,
                                    BigDecimal totalAmount, LocalDateTime createdAt) {
}
