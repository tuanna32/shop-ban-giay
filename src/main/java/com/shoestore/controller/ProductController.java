package com.shoestore.controller;

import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.dto.request.ProductRequest;
import com.shoestore.dto.request.ProductVariantRequest;
import com.shoestore.dto.response.ProductSummaryResponse;
import com.shoestore.exception.BusinessException;
import com.shoestore.exception.ResourceNotFoundException;
import com.shoestore.service.BrandService;
import com.shoestore.service.CategoryService;
import com.shoestore.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final BrandService brandService;
    private final CategoryService categoryService;

    @GetMapping
    public String list(@ModelAttribute("filter") ProductFilterRequest filter, Model model) {
        Page<ProductSummaryResponse> productPage = productService.searchAndFilter(filter);

        model.addAttribute("activeMenu", "products");
        model.addAttribute("productPage", productPage);
        model.addAttribute("brands", brandService.findAllActive());
        model.addAttribute("categories", categoryService.findAllActive());
        model.addAttribute("sizes", productService.getAvailableSizes());
        model.addAttribute("colors", productService.getAvailableColors());
        return "products/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("activeMenu", "products");
        model.addAttribute("product", productService.getDetail(id));
        if (!model.containsAttribute("variantRequest")) {
            ProductVariantRequest vr = new ProductVariantRequest();
            vr.setProductId(id);
            model.addAttribute("variantRequest", vr);
        }
        return "products/detail";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("activeMenu", "products");
        model.addAttribute("productRequest", new ProductRequest());
        model.addAttribute("brands", brandService.findAllActive());
        model.addAttribute("categories", categoryService.findAllActive());
        model.addAttribute("isEdit", false);
        return "products/form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("activeMenu", "products");
        model.addAttribute("productRequest", productService.getForEdit(id));
        model.addAttribute("brands", brandService.findAllActive());
        model.addAttribute("categories", categoryService.findAllActive());
        model.addAttribute("isEdit", true);
        return "products/form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("productRequest") ProductRequest request,
                       BindingResult bindingResult,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        boolean isEdit = request.getId() != null;
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeMenu", "products");
            model.addAttribute("brands", brandService.findAllActive());
            model.addAttribute("categories", categoryService.findAllActive());
            model.addAttribute("isEdit", isEdit);
            return "products/form";
        }
        try {
            if (isEdit) {
                productService.update(request.getId(), request);
                redirectAttributes.addFlashAttribute("successMessage", "Cập nhật sản phẩm thành công!");
                return "redirect:/products/" + request.getId();
            } else {
                Long newId = productService.create(request);
                redirectAttributes.addFlashAttribute("successMessage", "Tạo sản phẩm mới thành công! Bạn có thể thêm các biến thể Size/Màu bên dưới.");
                return "redirect:/products/" + newId;
            }
        } catch (BusinessException ex) {
            model.addAttribute("activeMenu", "products");
            model.addAttribute("brands", brandService.findAllActive());
            model.addAttribute("categories", categoryService.findAllActive());
            model.addAttribute("isEdit", isEdit);
            model.addAttribute("errorMessage", ex.getMessage());
            return "products/form";
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        productService.softDelete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa mềm sản phẩm thành công!");
        return "redirect:/products";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{productId}/variants/add")
    public String addVariant(@PathVariable Long productId,
                             @Valid @ModelAttribute("variantRequest") ProductVariantRequest request,
                             BindingResult bindingResult,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng nhập đầy đủ Size, Màu sắc, Tồn kho (>= 0) và Giá (> 0).");
            return "redirect:/products/" + productId;
        }
        try {
            productService.addVariant(productId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Thêm biến thể thành công!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/products/" + productId;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{productId}/variants/{variantId}/edit")
    public String editVariantForm(@PathVariable Long productId,
                                  @PathVariable Long variantId,
                                  Model model) {
        model.addAttribute("activeMenu", "products");
        model.addAttribute("product", productService.getDetail(productId));
        model.addAttribute("variantRequest", variantInProduct(productId, variantId));
        return "products/variant-form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{productId}/variants/{variantId}/update")
    public String updateVariant(@PathVariable Long productId,
                                @PathVariable Long variantId,
                                @Valid @ModelAttribute("variantRequest") ProductVariantRequest request,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        variantInProduct(productId, variantId);
        request.setId(variantId);
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeMenu", "products");
            model.addAttribute("product", productService.getDetail(productId));
            return "products/variant-form";
        }
        try {
            productService.updateVariant(variantId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật biến thể thành công!");
            return "redirect:/products/" + productId;
        } catch (BusinessException ex) {
            model.addAttribute("activeMenu", "products");
            model.addAttribute("product", productService.getDetail(productId));
            model.addAttribute("errorMessage", ex.getMessage());
            return "products/variant-form";
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{productId}/variants/{variantId}/delete")
    public String deleteVariant(@PathVariable Long productId,
                                @PathVariable Long variantId,
                                RedirectAttributes redirectAttributes) {
        variantInProduct(productId, variantId);
        productService.softDeleteVariant(variantId);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa mềm biến thể thành công!");
        return "redirect:/products/" + productId;
    }

    private ProductVariantRequest variantInProduct(Long productId, Long variantId) {
        ProductVariantRequest variant = productService.getVariantForEdit(variantId);
        if (!productId.equals(variant.getProductId())) {
            throw new ResourceNotFoundException("Biến thể không thuộc sản phẩm này.");
        }
        return variant;
    }
}
