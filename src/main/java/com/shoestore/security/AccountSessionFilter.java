package com.shoestore.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

final class AccountSessionFilter extends OncePerRequestFilter {
    private final CustomUserDetailsService users;

    AccountSessionFilter(CustomUserDetailsService users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var session = request.getSession(false);
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (session != null && authentication != null
                && session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY)
                        instanceof SecurityContext saved
                && saved.getAuthentication() == authentication
                && authentication.getPrincipal() instanceof CustomUserDetails previous) {
            try {
                var current = users.loadUserByUsername(previous.getUsername());
                if (!current.isEnabled()
                        || !Objects.equals(previous.getUpdatedAt(), current.getUpdatedAt())
                        || !Objects.equals(previous.getPassword(), current.getPassword())) {
                    new SecurityContextLogoutHandler().logout(request, response, authentication);
                }
            } catch (UsernameNotFoundException exception) {
                new SecurityContextLogoutHandler().logout(request, response, authentication);
            }
        }
        chain.doFilter(request, response);
    }
}
