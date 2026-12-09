package com.shoestore.controller;

import com.shoestore.dto.request.CustomerRequest;
import com.shoestore.entity.Customer;
import com.shoestore.repository.CustomerRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class CustomerController {

    private final CustomerRepository customerRepository;

    @GetMapping
    public String list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        String searchKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        Page<Customer> customerPage = customerRepository.searchActiveCustomers(
                searchKeyword,
                PageRequest.of(
                        Math.max(page, 0),
                        8,
                        Sort.by(Sort.Direction.DESC, "id")
                )
        );

        model.addAttribute("activeMenu", "customers");
        model.addAttribute("customerPage", customerPage);
        model.addAttribute("keyword", searchKeyword);

        return "customers/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("activeMenu", "customers");
        model.addAttribute("customerRequest", new CustomerRequest());
        model.addAttribute("isEdit", false);
        return "customers/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        Customer customer = customerRepository.findByIdAndIsDeletedFalse(id).orElse(null);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy khách hàng cần sửa.");
            return "redirect:/customers";
        }

        model.addAttribute("activeMenu", "customers");
        model.addAttribute("customerRequest", toRequest(customer));
        model.addAttribute("isEdit", true);
        return "customers/form";
    }

    @PostMapping("/save")
    public String save(
            @Valid @ModelAttribute("customerRequest") CustomerRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        boolean isEdit = request.getId() != null;

        if (bindingResult.hasErrors()) {
            model.addAttribute("activeMenu", "customers");
            model.addAttribute("isEdit", isEdit);
            return "customers/form";
        }

        Customer customer;
        if (isEdit) {
            customer = customerRepository.findByIdAndIsDeletedFalse(request.getId()).orElse(null);
            if (customer == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Khách hàng không tồn tại hoặc đã bị xóa.");
                return "redirect:/customers";
            }
        } else {
            customer = new Customer();
            customer.setIsDeleted(false);
        }

        customer.setFullName(request.getFullName().trim());
        customer.setPhone(request.getPhone().trim());
        customer.setEmail(clean(request.getEmail()));
        customer.setAddress(clean(request.getAddress()));
        customer.setNote(clean(request.getNote()));

        customerRepository.save(customer);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                isEdit ? "Cập nhật khách hàng thành công!" : "Thêm khách hàng thành công!"
        );

        return "redirect:/customers";
    }

    @PostMapping("/{id}/delete")
    public String delete(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        Customer customer = customerRepository.findByIdAndIsDeletedFalse(id).orElse(null);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy khách hàng cần xóa.");
            return "redirect:/customers";
        }

        customer.setIsDeleted(true);
        customerRepository.save(customer);

        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa khách hàng thành công!");
        return "redirect:/customers";
    }

    private CustomerRequest toRequest(Customer customer) {
        CustomerRequest request = new CustomerRequest();
        request.setId(customer.getId());
        request.setFullName(customer.getFullName());
        request.setPhone(customer.getPhone());
        request.setEmail(customer.getEmail());
        request.setAddress(customer.getAddress());
        request.setNote(customer.getNote());
        return request;
    }

    private String clean(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}