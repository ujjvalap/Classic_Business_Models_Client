package com.classicbusinessmodel.classicbusinessmodel.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class ProductPageController {

    @GetMapping("/product-list/{productLine}")
    public String showProductList(
            @PathVariable String productLine,
            Model model) {

        model.addAttribute("productLine", productLine);

        return "products";
    }
}