package com.shoestore.config;

import com.shoestore.entity.Role;
import com.shoestore.entity.User;
import com.shoestore.enums.RoleName;
import com.shoestore.repository.RoleRepository;
import com.shoestore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "shoestore.demo.accounts", havingValue = "true")
public class AccountDemoData implements ApplicationRunner {
    private static final List<String> SURNAMES = List.of("Nguyễn", "Trần", "Lê", "Phạm", "Võ", "Đặng");
    private static final List<String> NAMES = List.of("Minh Anh", "Gia Huy", "Thu Hà", "Đức Minh", "Ngọc Linh");
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        seed(RoleName.ROLE_STAFF, "demo_staff_", 16, "0801");
        seed(RoleName.ROLE_USER, "demo_customer_", 28, "0802");
    }

    private void seed(RoleName name, String prefix, int count, String phonePrefix) {
        Role role = roles.findByName(name).orElseGet(() -> roles.save(Role.builder()
                .name(name).description(name == RoleName.ROLE_STAFF ? "Nhân viên" : "Khách hàng").build()));
        for (int index = 0; index < count; index++) {
            String username = prefix + String.format(Locale.ROOT, "%02d", index + 1);
            String email = username + "@shoestore.example";
            if (users.existsByUsername(username) || users.existsByEmail(email)) {
                continue;
            }
            String fullName = SURNAMES.get(index / NAMES.size()) + " " + NAMES.get(index % NAMES.size());
            users.save(User.builder().username(username).email(email).fullName(fullName)
                    .phone(phonePrefix + String.format(Locale.ROOT, "%06d", index + 1))
                    .password(encoder.encode(UUID.randomUUID().toString()))
                    .enabled(index % 5 != 0).roles(Set.of(role)).build());
        }
    }
}
