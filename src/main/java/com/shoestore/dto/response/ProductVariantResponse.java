package com.shoestore.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ProductVariantResponse {
    private Long id;
    private String variantSku;
    private String size;
    private String color;
    private Integer stockQuantity;
    private BigDecimal price;
}
