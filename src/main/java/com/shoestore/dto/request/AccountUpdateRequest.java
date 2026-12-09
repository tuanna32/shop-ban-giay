package com.shoestore.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AccountUpdateRequest(
        @NotBlank(message = "Vui lòng nhập họ tên")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự") String fullName,
        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Email không đúng định dạng")
        @Size(max = 100, message = "Email tối đa 100 ký tự") String email,
        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự") String phone,
        @NotNull(message = "Vui lòng chọn trạng thái") Boolean enabled,
        String password,
        String confirmPassword
) {}
