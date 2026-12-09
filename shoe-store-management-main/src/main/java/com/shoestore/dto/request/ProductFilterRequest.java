package com.shoestore.dto.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductFilterRequest {

    private String keyword;
    private Long brandId;
    private Long categoryId;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private String size;
    private String color;
    private String sortBy = "newest"; // newest, priceAsc, priceDesc, nameAsc
    private int page = 0;
    private int pageSize = 8;
}
