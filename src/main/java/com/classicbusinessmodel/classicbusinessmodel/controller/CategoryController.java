package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.dto.ProductLineDto;
import com.classicbusinessmodel.classicbusinessmodel.service.ProductApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Spring MVC controller for Product Categories using typed ProductLineDto and ProductApiService.
 */
@Controller
public class CategoryController {

    private static final List<String> DEFAULT_LINES = List.of(
            "Classic Cars", "Motorcycles", "Planes", "Ships",
            "Trains", "Trucks and Buses", "Vintage Cars");

    private final ProductApiService productApi;

    @Autowired
    public CategoryController(ProductApiService productApi) {
        this.productApi = productApi;
    }

    @GetMapping("/products")
    public String showCategories(
            @RequestParam(name = "search", defaultValue = "") String search,
            Model model) {

        String cleanSearch = search == null ? "" : search.trim();
        List<ProductLineDto> categories;
        String backendNotice = null;

        try {
            categories = productApi.getProductLines(cleanSearch);
        } catch (Exception ex) {
            categories = fallbackCategories(cleanSearch);
            backendNotice = "Showing default categories (backend unavailable at " + productApi.getBackendUrl() + ").";
        }

        model.addAttribute("categories", categories);
        model.addAttribute("search", cleanSearch);
        model.addAttribute("backendNotice", backendNotice);
        return "product/categories";
    }

    private List<ProductLineDto> fallbackCategories(String search) {
        String keyword = search.toLowerCase();
        List<ProductLineDto> rows = new ArrayList<>();
        for (String name : DEFAULT_LINES) {
            if (keyword.isEmpty() || name.toLowerCase().contains(keyword)) {
                rows.add(new ProductLineDto(name));
            }
        }
        return rows;
    }
}
