package com.shoestore.controller.api;

import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.entity.User;
import com.shoestore.security.CustomUserDetails;
import com.shoestore.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "");
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password)
        );
        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
        return ResponseEntity.ok(buildUserPayload(user));
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        User created = authService.registerStaff(request);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", "Đăng ký tài khoản nhân viên thành công!");
        res.put("id", created.getId());
        res.put("username", created.getUsername());
        res.put("fullName", created.getFullName());
        res.put("role", "ROLE_STAFF");
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping("/register-user")
    public ResponseEntity<Map<String, Object>> registerUser(@Valid @RequestBody RegisterRequest request) {
        User created = authService.registerUser(request);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", "Đăng ký tài khoản khách hàng thành công! Hãy đăng nhập để mua sắm.");
        res.put("id", created.getId());
        res.put("username", created.getUsername());
        res.put("fullName", created.getFullName());
        res.put("role", "ROLE_USER");
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(Authentication authentication) {
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(buildUserPayload(user));
    }

    private Map<String, Object> buildUserPayload(CustomUserDetails user) {
        List<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        boolean isAdmin = roles.contains("ROLE_ADMIN");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("fullName", user.getFullName());
        data.put("roles", roles);
        data.put("isAdmin", isAdmin);
        return data;
    }
}
