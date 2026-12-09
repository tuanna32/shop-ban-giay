package com.shoestore.controller;

import com.shoestore.dto.request.AccountUpdateRequest;
import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.enums.RoleName;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/accounts/{group:staff|customers}")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accounts;

    @GetMapping
    public String list(@PathVariable String group, @RequestParam(defaultValue = "") String query,
                       @RequestParam(required = false) Boolean enabled, @RequestParam(defaultValue = "0") int page,
                       Model model) {
        describe(group, model);
        model.addAttribute("query", query);
        model.addAttribute("enabled", enabled);
        var role = role(group);
        var results = accounts.list(role, query, enabled, page);
        if (page > 0 && page >= results.getTotalPages()) {
            model.asMap().clear();
            model.addAttribute("query", query);
            model.addAttribute("enabled", enabled);
            model.addAttribute("page", Math.max(0, results.getTotalPages() - 1));
            return "redirect:/accounts/" + group;
        }
        model.addAttribute("accounts", results);
        model.addAttribute("totals", accounts.totals(role));
        return "accounts/list";
    }

    @GetMapping("/new")
    public String newAccount(@PathVariable String group, Model model) {
        model.addAttribute("account", new RegisterRequest());
        return form(group, null, model);
    }

    @PostMapping("/new")
    public String create(@PathVariable String group, @Valid @ModelAttribute("account") RegisterRequest request,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                accounts.create(role(group), request);
                return success(group, "Đã tạo tài khoản.", redirect);
            } catch (BusinessException exception) {
                model.addAttribute("errorMessage", exception.getMessage());
            }
        }
        return form(group, null, model);
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable String group, @PathVariable Long id, Model model) {
        var account = accounts.get(role(group), id);
        model.addAttribute("account", account);
        model.addAttribute("username", account.username());
        return form(group, id, model);
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable String group, @PathVariable Long id,
                         @Valid @ModelAttribute("account") AccountUpdateRequest request,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                accounts.update(role(group), id, request);
                return success(group, "Đã cập nhật tài khoản.", redirect);
            } catch (BusinessException exception) {
                model.addAttribute("errorMessage", exception.getMessage());
            }
        }
        model.addAttribute("username", accounts.get(role(group), id).username());
        return form(group, id, model);
    }

    @GetMapping("/{id}/delete")
    public String confirmDelete(@PathVariable String group, @PathVariable Long id, Model model) {
        describe(group, model);
        model.addAttribute("account", accounts.get(role(group), id));
        return "accounts/delete";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable String group, @PathVariable Long id, RedirectAttributes redirect) {
        accounts.delete(role(group), id);
        return success(group, "Đã xóa tài khoản khỏi danh sách.", redirect);
    }

    private String form(String group, Long id, Model model) {
        describe(group, model);
        model.addAttribute("accountId", id);
        return "accounts/form";
    }

    private String success(String group, String message, RedirectAttributes redirect) {
        redirect.addFlashAttribute("successMessage", message);
        return "redirect:/accounts/" + group;
    }

    private void describe(String group, Model model) {
        model.addAttribute("group", group);
        model.addAttribute("activeMenu", group);
        model.addAttribute("title", group.equals("staff") ? "Nhân viên" : "Khách hàng");
    }

    private RoleName role(String group) {
        return switch (group) {
            case "staff" -> RoleName.ROLE_STAFF;
            case "customers" -> RoleName.ROLE_USER;
            default -> throw new ResourceNotFoundException("Không tìm thấy nhóm tài khoản.");
        };
    }
}
