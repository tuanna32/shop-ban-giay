package com.shoestore.controller;

import com.shoestore.dto.request.OrderItemRequest;
import com.shoestore.dto.request.OrderRequest;
import com.shoestore.dto.response.OrderSummaryResponse;
import com.shoestore.enums.OrderStatus;
import com.shoestore.exception.BusinessException;
import com.shoestore.service.OrderService;
import com.shoestore.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final ProductService productService;

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) OrderStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       Model model) {
        Page<OrderSummaryResponse> orderPage = orderService.findAll(
                keyword, status, PageRequest.of(Math.max(page, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        model.addAttribute("activeMenu", "orders");
        model.addAttribute("orderPage", orderPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", OrderStatus.values());
        return "orders/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("activeMenu", "orders");
        model.addAttribute("order", orderService.getDetail(id));
        model.addAttribute("statuses", OrderStatus.values());
        return "orders/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        OrderRequest orderRequest = new OrderRequest();
        orderRequest.setItems(List.of(new OrderItemRequest(null, 1)));

        model.addAttribute("activeMenu", "orders");
        model.addAttribute("orderRequest", orderRequest);
        model.addAttribute("variants", productService.getAvailableVariantsForOrder());
        return "orders/form";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("orderRequest") OrderRequest request,
                         BindingResult bindingResult,
                         Authentication authentication,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeMenu", "orders");
            model.addAttribute("variants", productService.getAvailableVariantsForOrder());
            return "orders/form";
        }
        try {
            Long orderId = orderService.create(request, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Tạo đơn hàng thành công!");
            return "redirect:/orders/" + orderId;
        } catch (BusinessException ex) {
            model.addAttribute("activeMenu", "orders");
            model.addAttribute("variants", productService.getAvailableVariantsForOrder());
            model.addAttribute("errorMessage", ex.getMessage());
            return "orders/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("activeMenu", "orders");
        model.addAttribute("orderRequest", orderService.getForEdit(id));
        model.addAttribute("orderDetail", orderService.getDetail(id));
        return "orders/edit";
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("orderRequest") OrderRequest request,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeMenu", "orders");
            model.addAttribute("orderDetail", orderService.getDetail(id));
            return "orders/edit";
        }
        try {
            orderService.updateCustomerInfo(id, request);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thông tin đơn hàng thành công!");
            return "redirect:/orders/" + id;
        } catch (BusinessException ex) {
            model.addAttribute("activeMenu", "orders");
            model.addAttribute("orderDetail", orderService.getDetail(id));
            model.addAttribute("errorMessage", ex.getMessage());
            return "orders/edit";
        }
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam OrderStatus status,
                               RedirectAttributes redirectAttributes) {
        try {
            orderService.updateStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật trạng thái đơn hàng thành công!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        orderService.softDelete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa mềm đơn hàng thành công!");
        return "redirect:/orders";
    }
}
