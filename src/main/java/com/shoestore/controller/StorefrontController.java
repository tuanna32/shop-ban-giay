package com.shoestore.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Điều hướng tới Trang Khách Hàng (Sneaker Hub Storefront) tại /shop.
 */
@Controller
public class StorefrontController {

    @GetMapping("/shop")
    public String storefrontPage() {
        return "shop/index";
    }
}
