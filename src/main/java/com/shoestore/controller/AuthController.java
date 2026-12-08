package com.shoestore.controller;

import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.exception.BusinessException;
import com.shoestore.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerRequest", new RegisterRequest());
        model.addAttribute("isCustomerMode", false);
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerRequest") RegisterRequest request,
                           BindingResult bindingResult,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("isCustomerMode", false);
            return "auth/register";
        }
        try {
            authService.registerStaff(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đăng ký tài khoản nhân viên thành công! Vui lòng đăng nhập.");
            return "redirect:/login";
        } catch (BusinessException ex) {
            model.addAttribute("isCustomerMode", false);
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/register-user")
    public String registerUserPage(Model model) {
        model.addAttribute("registerRequest", new RegisterRequest());
        model.addAttribute("isCustomerMode", true);
        return "auth/register";
    }

    @PostMapping("/register-user")
    public String registerUser(@Valid @ModelAttribute("registerRequest") RegisterRequest request,
                               BindingResult bindingResult,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("isCustomerMode", true);
            return "auth/register";
        }
        try {
            authService.registerUser(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đăng ký tài khoản khách hàng thành công! Vui lòng đăng nhập để vào Shop.");
            return "redirect:/login";
        } catch (BusinessException ex) {
            model.addAttribute("isCustomerMode", true);
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/403")
    public String accessDenied() {
        return "error/403";
    }
}
