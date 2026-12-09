package com.classicbusinessmodel.classicbusinessmodel.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CategoryController {

    // Screen 2: Product Category Dashboard
    @GetMapping("/products")
    public String showCategories() {

        return "categories";
    }
}
