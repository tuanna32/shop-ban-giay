package com.shoestore.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductRequest {

    private Long id;

    @NotBlank(message = "Mã SKU không được để trống")
    @Size(max = 50, message = "Mã SKU tối đa 50 ký tự")
    private String sku;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    @Size(max = 200, message = "Tên sản phẩm tối đa 200 ký tự")
    private String name;

    private String description;

    @Size(max = 500, message = "URL hình ảnh tối đa 500 ký tự")
    private String imageUrl;

    @NotNull(message = "Vui lòng chọn hãng giày")
    private Long brandId;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Long categoryId;

    // Biến thể khởi tạo tùy chọn khi tạo mới sản phẩm
    private String initialSize;
    private String initialColor;

    @Min(value = 0, message = "Số lượng tồn kho không được âm")
    private Integer initialStock;

    @DecimalMin(value = "0.0", inclusive = true, message = "Giá không được âm")
    private BigDecimal initialPrice;
}
