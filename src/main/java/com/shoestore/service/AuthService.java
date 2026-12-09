package com.shoestore.service;

import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.entity.User;
import com.shoestore.exception.BusinessException;
import java.nio.charset.StandardCharsets;

public interface AuthService {
    static void validatePassword(String password) {
        if (password == null || password.isBlank() || password.length() < 6
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("Mật khẩu cần ít nhất 6 ký tự và không quá 72 byte.");
        }
    }

    User registerStaff(RegisterRequest request);
    User registerUser(RegisterRequest request);
}
