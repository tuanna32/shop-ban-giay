package com.shoestore.controller;

import com.shoestore.dto.request.CategoryRequest;
import com.shoestore.entity.Category;
import com.shoestore.exception.BusinessException;
import com.shoestore.service.CategoryService;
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
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "8") int size,
                       Model model) {
        Page<Category> categoryPage = categoryService.findAll(
                keyword, PageRequest.of(Math.max(page, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        model.addAttribute("activeMenu", "categories");
        model.addAttribute("categoryPage", categoryPage);
        model.addAttribute("keyword", keyword);
        return "categories/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("activeMenu", "categories");
        model.addAttribute("category", categoryService.findById(id));
        model.addAttribute("productCount", categoryService.countProductsByCategory(id));
        return "categories/detail";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("activeMenu", "categories");
        model.addAttribute("categoryRequest", new CategoryRequest());
        model.addAttribute("isEdit", false);
        return "categories/form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Category category = categoryService.findById(id);
        CategoryRequest dto = new CategoryRequest();
        dto.setId(category.getId());
        dto.setName(category.getName());
        dto.setDescription(category.getDescription());

        model.addAttribute("activeMenu", "categories");
        model.addAttribute("categoryRequest", dto);
        model.addAttribute("isEdit", true);
        return "categories/form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("categoryRequest") CategoryRequest request,
                       BindingResult bindingResult,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        boolean isEdit = request.getId() != null;
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeMenu", "categories");
            model.addAttribute("isEdit", isEdit);
            return "categories/form";
        }
        try {
            if (isEdit) {
                categoryService.update(request.getId(), request);
                redirectAttributes.addFlashAttribute("successMessage", "Cập nhật danh mục thành công!");
            } else {
                categoryService.create(request);
                redirectAttributes.addFlashAttribute("successMessage", "Thêm danh mục mới thành công!");
            }
            return "redirect:/categories";
        } catch (BusinessException ex) {
            model.addAttribute("activeMenu", "categories");
            model.addAttribute("isEdit", isEdit);
            model.addAttribute("errorMessage", ex.getMessage());
            return "categories/form";
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.softDelete(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa mềm danh mục thành công!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/categories";
    }
}
