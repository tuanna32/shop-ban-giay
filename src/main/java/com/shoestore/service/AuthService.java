package com.shoestore.service;

import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.entity.User;

public interface AuthService {
    User registerStaff(RegisterRequest request);
    User registerUser(RegisterRequest request);
}
