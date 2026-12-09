
package com.shoestore.controller;

import com.shoestore.entity.ProductVariant;
import com.shoestore.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final ProductVariantRepository productVariantRepository;

    @GetMapping("/low-stock")
    public String lowStock(Model model) {

        List<ProductVariant> danhSach =
                productVariantRepository.findLowStockVariants(5);

        model.addAttribute("activeMenu", "inventory");
        model.addAttribute("danhSach", danhSach);
        model.addAttribute("tongSanPhamSapHet", danhSach.size());

        return "inventory/low-stock";
    }
}
