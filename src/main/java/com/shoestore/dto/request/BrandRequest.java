package com.shoestore.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BrandRequest {

    private Long id;

    @NotBlank(message = "Tên hãng không được để trống")
    @Size(max = 100, message = "Tên hãng tối đa 100 ký tự")
    private String name;

    @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
    private String description;

    @Size(max = 500, message = "URL logo tối đa 500 ký tự")
    private String logoUrl;
}
