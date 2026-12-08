package com.shoestore.controller;

import com.shoestore.dto.request.ProductFilterRequest;
import com.shoestore.service.DashboardService;
import com.shoestore.service.OrderService;
import com.shoestore.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final OrderService orderService;
    private final ProductService productService;

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("activeMenu", "dashboard");
        model.addAttribute("stats", dashboardService.getStats());

        model.addAttribute("recentOrders", orderService.findAll(
                null, null, PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"))
        ).getContent());

        ProductFilterRequest filter = new ProductFilterRequest();
        filter.setPage(0);
        filter.setPageSize(5);
        filter.setSortBy("newest");
        model.addAttribute("recentProducts", productService.searchAndFilter(filter).getContent());

        return "dashboard/index";
    }
}
