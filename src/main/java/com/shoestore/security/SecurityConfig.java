package com.shoestore.security;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    /**
     * FilterChain 1: REST API (/api/**) phục vụ cả Trang Khách Hàng (/shop), Frontend độc lập & Postman.
     * Hỗ trợ đồng thời HTTP Basic Auth (stateless header) và Session cookie sau khi Form Login.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/api/**")
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.requireCsrfProtectionMatcher(request ->
                        !Set.of("GET", "HEAD", "OPTIONS", "TRACE").contains(request.getMethod())
                        && (request.getRequestURI().substring(request.getContextPath().length()).startsWith("/api/accounts/")
                            || request.getRequestURI().substring(request.getContextPath().length()).equals("/api/auth/register"))
                        && request.getSession(false) != null
                        && request.getSession(false).getAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY) != null))
                .addFilterBefore(new AccountSessionFilter(userDetailsService), AuthorizationFilter.class)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/register-user").permitAll()
                        .requestMatchers("/api/auth/register", "/api/accounts/staff/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/accounts/customers").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers("/api/accounts/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").hasAnyRole("USER", "STAFF", "ADMIN")
                        .requestMatchers("/api/public/orders/mine").hasRole("USER")
                        .requestMatchers("/api/public/**").hasAnyRole("USER", "STAFF", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/brands/**", "/api/categories/**", "/api/products/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/brands/**", "/api/categories/**", "/api/products/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "STAFF")
                )
                .httpBasic(basic -> basic.authenticationEntryPoint((req, res, ex) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"error\":\"Vui lòng đăng nhập hoặc kiểm tra lại tên đăng nhập / mật khẩu\"}");
                }))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) -> {
                            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            res.setContentType("application/json;charset=UTF-8");
                            res.getWriter().write("{\"error\":\"Phiên đăng nhập không hợp lệ, vui lòng đăng nhập lại\"}");
                        })
                        .accessDeniedHandler((req, res, deniedEx) -> {
                            res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            res.setContentType("application/json;charset=UTF-8");
                            res.getWriter().write("{\"error\":\"403 - Bạn không có quyền thực hiện thao tác này\"}");
                        })
                );

        return http.build();
    }

    /**
     * FilterChain 2: Web MVC (Thymeleaf + Bootstrap 5).
     * Bắt buộc đăng nhập User khi vào /shop; chỉ ADMIN/STAFF mới vào được /dashboard và trang quản trị.
     */
    @Bean
    @Order(2)
    public SecurityFilterChain webSecurityFilterChain(HttpSecurity http) throws Exception {
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();

        SavedRequestAwareAuthenticationSuccessHandler adminSuccessHandler = new SavedRequestAwareAuthenticationSuccessHandler();
        adminSuccessHandler.setRequestCache(requestCache);
        adminSuccessHandler.setDefaultTargetUrl("/dashboard");

        http
                .addFilterBefore(new AccountSessionFilter(userDetailsService), AuthorizationFilter.class)
                .requestCache(cache -> cache.requestCache(requestCache))
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/register-user", "/favicon.ico", "/css/**", "/js/**", "/images/**", "/error", "/403").permitAll()
                        .requestMatchers(HttpMethod.GET, "/accounts/customers").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers("/register", "/accounts/**").hasRole("ADMIN")
                        .requestMatchers("/shop", "/shop/**").hasAnyRole("USER", "STAFF", "ADMIN")
                        .requestMatchers("/brands/new", "/brands/save", "/brands/*/edit", "/brands/*/delete").hasRole("ADMIN")
                        .requestMatchers("/categories/new", "/categories/save", "/categories/*/edit", "/categories/*/delete").hasRole("ADMIN")
                        .requestMatchers("/products/new", "/products/save", "/products/*/edit", "/products/*/delete").hasRole("ADMIN")
                        .requestMatchers("/products/*/variants/**").hasRole("ADMIN")
                        .requestMatchers("/orders/*/delete").hasRole("ADMIN")
                        .requestMatchers("/", "/dashboard", "/products/**", "/brands/**", "/categories/**", "/orders/**").hasAnyRole("ADMIN", "STAFF")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler((request, response, authentication) -> {
                            Set<String> roles = authentication.getAuthorities().stream()
                                    .map(GrantedAuthority::getAuthority)
                                    .collect(Collectors.toSet());
                            // Tài khoản khách hàng (ROLE_USER) luôn đi thẳng vào /shop, không bao giờ vào /dashboard
                            if (!roles.contains("ROLE_ADMIN") && !roles.contains("ROLE_STAFF")) {
                                response.sendRedirect(request.getContextPath() + "/shop");
                                return;
                            }
                            SavedRequest saved = requestCache.getRequest(request, response);
                            if (saved != null && saved.getRedirectUrl().contains("/shop")) {
                                response.sendRedirect(saved.getRedirectUrl());
                                return;
                            }
                            adminSuccessHandler.onAuthenticationSuccess(request, response, authentication);
                        })
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/403")
                );

        return http.build();
    }
}
