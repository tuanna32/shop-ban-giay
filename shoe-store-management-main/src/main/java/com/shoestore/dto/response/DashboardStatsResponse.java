package com.shoestore.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class DashboardStatsResponse {
    private long totalProducts;
    private long totalStock;
    private long totalBrands;
    private long totalCategories;
    private long totalOrders;
    private long pendingOrders;
    private BigDecimal totalRevenue;
}
