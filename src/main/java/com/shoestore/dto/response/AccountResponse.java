package com.shoestore.dto.response;

import com.shoestore.entity.User;

import java.time.LocalDateTime;

public record AccountResponse(Long id, String username, String fullName, String email,
                              String phone, boolean enabled, LocalDateTime createdAt) {
    public static AccountResponse from(User user) {
        return new AccountResponse(user.getId(), user.getUsername(), user.getFullName(), user.getEmail(),
                user.getPhone(), Boolean.TRUE.equals(user.getEnabled()), user.getCreatedAt());
    }
}
