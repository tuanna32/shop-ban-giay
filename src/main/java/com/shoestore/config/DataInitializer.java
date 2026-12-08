package com.shoestore.config;

import com.shoestore.entity.User;
import com.shoestore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Đảm bảo mật khẩu các tài khoản mẫu trong data.sql luôn được mã hóa chuẩn BCrypt
 * ngay khi ứng dụng khởi động lần đầu.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final String INIT_PASSWORD_MARKER = "{INIT_123456}";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureDefaultPassword("admin", "123456");
        ensureDefaultPassword("staff", "123456");
    }

    private void ensureDefaultPassword(String username, String rawPassword) {
        userRepository.findByUsernameAndIsDeletedFalse(username).ifPresent(user -> {
            if (INIT_PASSWORD_MARKER.equals(user.getPassword())) {
                user.setPassword(passwordEncoder.encode(rawPassword));
                userRepository.save(user);
                log.info("Đã mã hóa BCrypt mật khẩu khởi tạo cho tài khoản '{}'.", username);
            }
        });
    }
}
