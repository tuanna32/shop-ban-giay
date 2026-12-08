package com.shoestore.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class OrderRequest {

    private Long id;

    @NotBlank(message = "Tên khách hàng không được để trống")
    @Size(max = 120, message = "Tên khách hàng tối đa 120 ký tự")
    private String customerName;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
    private String customerPhone;

    @NotBlank(message = "Địa chỉ giao hàng không được để trống")
    @Size(max = 300, message = "Địa chỉ tối đa 300 ký tự")
    private String shippingAddress;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String note;

    @Valid
    private List<OrderItemRequest> items = new ArrayList<>();
}
