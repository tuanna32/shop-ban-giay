package com.shoestore.service;

import com.shoestore.dto.request.AccountUpdateRequest;
import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.dto.response.AccountResponse;
import com.shoestore.entity.User;
import com.shoestore.enums.RoleName;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final UserRepository users;
    private final AuthService auth;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public Page<AccountResponse> list(RoleName role, String query, Boolean enabled, int page) {
        if (page < 0 || query.length() > 100) {
            throw new BusinessException("Trang hoặc từ khóa tìm kiếm không hợp lệ.");
        }
        Specification<User> scope = groupScope(role);
        if (enabled != null) {
            scope = scope.and((root, cq, cb) -> cb.equal(root.get("enabled"), enabled));
        }
        if (!query.isBlank()) {
            String pattern = "%" + query.strip().toLowerCase(Locale.ROOT)
                    .replace("!", "!!").replace("%", "!%").replace("_", "!_").replace("[", "![") + "%";
            scope = scope.and((root, cq, cb) -> cb.or(
                    cb.like(cb.lower(root.get("username")), pattern, '!'),
                    cb.like(cb.lower(root.get("fullName")), pattern, '!'),
                    cb.like(cb.lower(root.get("email")), pattern, '!'),
                    cb.like(cb.lower(root.get("phone")), pattern, '!')));
        }
        return users.findAll(scope, PageRequest.of(page, 12, Sort.by(Sort.Direction.DESC, "id")))
                .map(AccountResponse::from);
    }

    @Transactional
    public AccountResponse create(RoleName role, RegisterRequest request) {
        try {
            User user = role == RoleName.ROLE_STAFF ? auth.registerStaff(request) : auth.registerUser(request);
            return AccountResponse.from(user);
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException("Tên đăng nhập hoặc email đã được sử dụng.");
        }
    }

    @Transactional
    public AccountResponse update(RoleName role, Long id, AccountUpdateRequest request) {
        User user = inGroup(users.findForUpdate(id), role);
        String email = request.email().strip();
        if (users.existsByEmailAndIdNot(email, id)) {
            throw new BusinessException("Email đã được sử dụng.");
        }
        if ((request.password() != null && !request.password().isEmpty())
                || (request.confirmPassword() != null && !request.confirmPassword().isEmpty())) {
            AuthService.validatePassword(request.password());
            if (!Objects.equals(request.password(), request.confirmPassword())) {
                throw new BusinessException("Mật khẩu xác nhận không khớp.");
            }
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        user.setFullName(request.fullName().strip());
        user.setEmail(email);
        user.setPhone(request.phone() == null ? null : request.phone().strip());
        user.setEnabled(request.enabled());
        try {
            return AccountResponse.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException("Email đã được sử dụng.");
        }
    }

    @Transactional(readOnly = true)
    public AccountResponse get(RoleName role, Long id) {
        return AccountResponse.from(inGroup(users.findById(id), role));
    }

    @Transactional(readOnly = true)
    public AccountTotals totals(RoleName role) {
        var scope = groupScope(role);
        long total = users.count(scope);
        long locked = users.count(scope.and((root, cq, cb) -> cb.isFalse(root.get("enabled"))));
        return new AccountTotals(total, Math.max(0, total - locked), locked);
    }

    public record AccountTotals(long total, long active, long locked) {}

    @Transactional
    public void delete(RoleName role, Long id) {
        User user = inGroup(users.findForUpdate(id), role);
        user.setEnabled(false);
        user.setIsDeleted(true);
    }

    private Specification<User> groupScope(RoleName role) {
        return (root, cq, cb) -> {
            var account = cq.subquery(Long.class);
            var member = account.from(User.class);
            account.select(member.get("id")).where(cb.equal(member.get("id"), root.get("id")),
                    cb.equal(member.join("roles").get("name"), role));
            return cb.and(cb.isFalse(root.get("isDeleted")), cb.exists(account), cb.equal(cb.size(root.get("roles")), 1));
        };
    }

    private User inGroup(Optional<User> candidate, RoleName role) {
        return candidate.filter(account -> !Boolean.TRUE.equals(account.getIsDeleted()))
                .filter(account -> account.getRoles().size() == 1
                        && account.getRoles().iterator().next().getName() == role)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản trong nhóm này."));
    }
}
