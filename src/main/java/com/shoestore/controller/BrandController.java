package com.shoestore.controller;

import com.shoestore.dto.request.BrandRequest;
import com.shoestore.entity.Brand;
import com.shoestore.exception.BusinessException;
import com.shoestore.service.BrandService;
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
@RequestMapping("/brands")
@RequiredArgsConstructor
public class BrandController {

    private final BrandService brandService;

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "8") int size,
                       Model model) {
        Page<Brand> brandPage = brandService.findAll(
                keyword, PageRequest.of(Math.max(page, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        model.addAttribute("activeMenu", "brands");
        model.addAttribute("brandPage", brandPage);
        model.addAttribute("keyword", keyword);
        return "brands/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("activeMenu", "brands");
        model.addAttribute("brand", brandService.findById(id));
        model.addAttribute("productCount", brandService.countProductsByBrand(id));
        return "brands/detail";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("activeMenu", "brands");
        model.addAttribute("brandRequest", new BrandRequest());
        model.addAttribute("isEdit", false);
        return "brands/form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Brand brand = brandService.findById(id);
        BrandRequest dto = new BrandRequest();
        dto.setId(brand.getId());
        dto.setName(brand.getName());
        dto.setDescription(brand.getDescription());
        dto.setLogoUrl(brand.getLogoUrl());

        model.addAttribute("activeMenu", "brands");
        model.addAttribute("brandRequest", dto);
        model.addAttribute("isEdit", true);
        return "brands/form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("brandRequest") BrandRequest request,
                       BindingResult bindingResult,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        boolean isEdit = request.getId() != null;
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeMenu", "brands");
            model.addAttribute("isEdit", isEdit);
            return "brands/form";
        }
        try {
            if (isEdit) {
                brandService.update(request.getId(), request);
                redirectAttributes.addFlashAttribute("successMessage", "Cập nhật hãng giày thành công!");
            } else {
                brandService.create(request);
                redirectAttributes.addFlashAttribute("successMessage", "Thêm hãng giày mới thành công!");
            }
            return "redirect:/brands";
        } catch (BusinessException ex) {
            model.addAttribute("activeMenu", "brands");
            model.addAttribute("isEdit", isEdit);
            model.addAttribute("errorMessage", ex.getMessage());
            return "brands/form";
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            brandService.softDelete(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa mềm hãng giày thành công!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/brands";
    }
}
