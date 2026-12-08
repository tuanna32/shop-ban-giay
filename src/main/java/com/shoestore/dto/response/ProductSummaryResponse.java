package com.shoestore.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ProductSummaryResponse {
    private Long id;
    private String sku;
    private String name;
    private String imageUrl;
    private String brandName;
    private String categoryName;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private int totalStock;
    private int variantCount;
    private List<String> sizes;
    private List<String> colors;
    private LocalDateTime createdAt;
}
