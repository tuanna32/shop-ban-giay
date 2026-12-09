package com.shoestore.service.impl;

import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.entity.Role;
import com.shoestore.entity.User;
import com.shoestore.enums.RoleName;
import com.shoestore.exception.BusinessException;
import com.shoestore.repository.RoleRepository;
import com.shoestore.repository.UserRepository;
import com.shoestore.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public User registerStaff(RegisterRequest request) {
        return registerWithRole(request, RoleName.ROLE_STAFF, "Nhân viên bán hàng");
    }

    @Override
    @Transactional
    public User registerUser(RegisterRequest request) {
        return registerWithRole(request, RoleName.ROLE_USER, "Khách hàng mua sắm");
    }

    private User registerWithRole(RegisterRequest request, RoleName roleName, String roleDescription) {
        AuthService.validatePassword(request.getPassword());
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException("Mật khẩu xác nhận không khớp.");
        }
        if (userRepository.existsByUsername(request.getUsername().trim())) {
            throw new BusinessException("Tên đăng nhập đã tồn tại.");
        }
        if (userRepository.existsByEmail(request.getEmail().trim())) {
            throw new BusinessException("Email đã được sử dụng.");
        }

        Role role = roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name(roleName)
                        .description(roleDescription)
                        .build()));

        User user = User.builder()
                .username(request.getUsername().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .email(request.getEmail().trim())
                .phone(request.getPhone() != null ? request.getPhone().trim() : null)
                .enabled(true)
                .roles(Set.of(role))
                .build();

        return userRepository.save(user);
    }
}
