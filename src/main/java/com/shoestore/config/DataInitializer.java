package com.shoestore.config;

import com.shoestore.entity.Role;
import com.shoestore.entity.User;
import com.shoestore.enums.RoleName;
import com.shoestore.repository.RoleRepository;
import com.shoestore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Đảm bảo mật khẩu các tài khoản mẫu luôn được mã hóa chuẩn BCrypt
 * và tự động khởi tạo tài khoản khách hàng mẫu (user / 123456, ROLE_USER) khi khởi động.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final String INIT_PASSWORD_MARKER = "{INIT_123456}";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureDefaultPassword("admin", "123456");
        ensureDefaultPassword("staff", "123456");
        ensureDefaultPassword("user", "123456");
        ensureDefaultCustomerUser();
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

    private void ensureDefaultCustomerUser() {
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name(RoleName.ROLE_USER)
                        .description("Khách hàng - Mua sắm và đặt hàng trên trang Shop")
                        .build()));

        if (!userRepository.existsByUsername("user")) {
            User customer = User.builder()
                    .username("user")
                    .password(passwordEncoder.encode("123456"))
                    .fullName("Khách Hàng ShoeStore")
                    .email("user@shoestore.vn")
                    .phone("0901000003")
                    .enabled(true)
                    .roles(Set.of(userRole))
                    .build();
            userRepository.save(customer);
            log.info("Đã khởi tạo tài khoản khách hàng mẫu 'user' (ROLE_USER).");
        }
    }
}
