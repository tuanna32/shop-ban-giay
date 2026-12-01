package com.shoestore.service;

import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.entity.Role;
import com.shoestore.entity.User;
import com.shoestore.enums.RoleName;
import com.shoestore.exception.BusinessException;
import com.shoestore.repository.RoleRepository;
import com.shoestore.repository.UserRepository;
import com.shoestore.security.CustomUserDetails;
import com.shoestore.security.CustomUserDetailsService;
import com.shoestore.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit Tests - Auth, UserDetails & BCrypt (TC-001 -> TC-012)")
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest buildValidRegister() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("  staff02  ");
        req.setPassword("Secret123");
        req.setConfirmPassword("Secret123");
        req.setFullName("  Nguyễn Văn An  ");
        req.setEmail("  staff02@shoestore.vn  ");
        req.setPhone(" 0901234567 ");
        return req;
    }

    @Test
    @DisplayName("TC-001: Đăng ký nhân viên mới hợp lệ gán ROLE_STAFF, trim chuỗi và mã hóa mật khẩu")
    void registerStaff_valid_assignsRoleStaffAndEncodesPassword() {
        RegisterRequest req = buildValidRegister();
        Role staffRole = Role.builder().id(2L).name(RoleName.ROLE_STAFF).build();

        when(userRepository.existsByUsername("staff02")).thenReturn(false);
        when(userRepository.existsByEmail("staff02@shoestore.vn")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_STAFF)).thenReturn(Optional.of(staffRole));
        when(passwordEncoder.encode("Secret123")).thenReturn("$2a$10$encodedHash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = authService.registerStaff(req);

        assertThat(saved.getUsername()).isEqualTo("staff02");
        assertThat(saved.getFullName()).isEqualTo("Nguyễn Văn An");
        assertThat(saved.getEmail()).isEqualTo("staff02@shoestore.vn");
        assertThat(saved.getPhone()).isEqualTo("0901234567");
        assertThat(saved.getPassword()).isEqualTo("$2a$10$encodedHash");
        assertThat(saved.getEnabled()).isTrue();
        assertThat(saved.getRoles()).extracting(Role::getName).containsExactly(RoleName.ROLE_STAFF);
    }

    @Test
    @DisplayName("TC-002: Tự động khởi tạo ROLE_STAFF khi chưa tồn tại trong DB")
    void registerStaff_missingRole_createsStaffRoleAutomatically() {
        RegisterRequest req = buildValidRegister();
        Role createdRole = Role.builder().id(2L).name(RoleName.ROLE_STAFF).description("Nhân viên bán hàng").build();

        when(userRepository.existsByUsername("staff02")).thenReturn(false);
        when(userRepository.existsByEmail("staff02@shoestore.vn")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_STAFF)).thenReturn(Optional.empty());
        when(roleRepository.save(any(Role.class))).thenReturn(createdRole);
        when(passwordEncoder.encode(any())).thenReturn("$2a$10$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = authService.registerStaff(req);

        verify(roleRepository).save(any(Role.class));
        assertThat(saved.getRoles()).containsExactly(createdRole);
    }

    @Test
    @DisplayName("TC-003: Đăng ký với số điện thoại null không gây NullPointerException")
    void registerStaff_nullPhone_handlesSafelyWithoutNpe() {
        RegisterRequest req = buildValidRegister();
        req.setPhone(null);
        Role staffRole = Role.builder().id(2L).name(RoleName.ROLE_STAFF).build();

        when(userRepository.existsByUsername("staff02")).thenReturn(false);
        when(userRepository.existsByEmail("staff02@shoestore.vn")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_STAFF)).thenReturn(Optional.of(staffRole));
        when(passwordEncoder.encode(any())).thenReturn("$2a$10$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = authService.registerStaff(req);

        assertThat(saved.getPhone()).isNull();
    }

    @Test
    @DisplayName("TC-004: Đăng ký thất bại khi mật khẩu xác nhận không khớp")
    void registerStaff_passwordMismatch_throwsBusinessException() {
        RegisterRequest req = buildValidRegister();
        req.setConfirmPassword("WrongPass");

        assertThatThrownBy(() -> authService.registerStaff(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("không khớp");
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-005: Đăng ký thất bại khi trùng tên đăng nhập")
    void registerStaff_duplicateUsername_throwsBusinessException() {
        RegisterRequest req = buildValidRegister();
        when(userRepository.existsByUsername("staff02")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerStaff(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Tên đăng nhập đã tồn tại");
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-006: Đăng ký thất bại khi trùng địa chỉ email")
    void registerStaff_duplicateEmail_throwsBusinessException() {
        RegisterRequest req = buildValidRegister();
        when(userRepository.existsByUsername("staff02")).thenReturn(false);
        when(userRepository.existsByEmail("staff02@shoestore.vn")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerStaff(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Email đã được sử dụng");
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-007: CustomUserDetails ánh xạ đúng quyền ROLE_ADMIN cho tài khoản hoạt động")
    void customUserDetails_activeAdmin_isEnabledWithAdminAuthority() {
        Role adminRole = Role.builder().name(RoleName.ROLE_ADMIN).build();
        User user = User.builder().id(1L).username("admin").password("hash").fullName("Admin").enabled(true).roles(Set.of(adminRole)).build();
        user.setIsDeleted(false);

        CustomUserDetails details = new CustomUserDetails(user);

        assertThat(details.isEnabled()).isTrue();
        assertThat(details.isAccountNonLocked()).isTrue();
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("TC-008: CustomUserDetails vô hiệu hóa đăng nhập nếu user bị xóa mềm (isDeleted=true)")
    void customUserDetails_softDeletedUser_isDisabled() {
        User user = User.builder().id(3L).username("oldstaff").password("hash").enabled(true).roles(Set.of()).build();
        user.setIsDeleted(true);

        CustomUserDetails details = new CustomUserDetails(user);

        assertThat(details.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("TC-009: CustomUserDetails vô hiệu hóa đăng nhập nếu tài khoản bị khóa (enabled=false)")
    void customUserDetails_lockedUser_isDisabled() {
        User user = User.builder().id(4L).username("locked").password("hash").enabled(false).roles(Set.of()).build();
        user.setIsDeleted(false);

        CustomUserDetails details = new CustomUserDetails(user);

        assertThat(details.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("TC-010: CustomUserDetailsService tải thành công người dùng đang hoạt động")
    void customUserDetailsService_existingUser_loadsSuccessfully() {
        CustomUserDetailsService uds = new CustomUserDetailsService(userRepository);
        User user = User.builder().id(1L).username("admin").password("hash").fullName("Admin").enabled(true)
                .roles(Set.of(Role.builder().name(RoleName.ROLE_ADMIN).build())).build();
        when(userRepository.findByUsernameAndIsDeletedFalse("admin")).thenReturn(Optional.of(user));

        UserDetails loaded = uds.loadUserByUsername("admin");

        assertThat(loaded.getUsername()).isEqualTo("admin");
    }

    @Test
    @DisplayName("TC-011: CustomUserDetailsService ném UsernameNotFoundException khi không tìm thấy user")
    void customUserDetailsService_unknownUser_throwsUsernameNotFound() {
        CustomUserDetailsService uds = new CustomUserDetailsService(userRepository);
        when(userRepository.findByUsernameAndIsDeletedFalse("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> uds.loadUserByUsername("ghost"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    @DisplayName("TC-012: Kiểm chứng bảo mật BCrypt tạo salt ngẫu nhiên và không lưu mật khẩu dạng rõ")
    void bcryptEncoder_saltedHashesDifferAndMatchPlaintext() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash1 = encoder.encode("123456");
        String hash2 = encoder.encode("123456");

        assertThat(hash1).startsWith("$2a$10$").isNotEqualTo("123456").isNotEqualTo(hash2);
        assertThat(encoder.matches("123456", hash1)).isTrue();
        assertThat(encoder.matches("000000", hash1)).isFalse();
    }
}
