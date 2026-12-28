package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.dto.ProductDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.ProductPageDto;
import com.classicbusinessmodel.classicbusinessmodel.service.ProductApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Pure Spring MVC controller for Product Management using typed ProductDto and ProductApiService.
 */
@Controller
public class ProductPageController {

    private static final int PAGE_SIZE = 5;

    private final ProductApiService productApi;

    @Autowired
    public ProductPageController(ProductApiService productApi) {
        this.productApi = productApi;
    }

    @GetMapping("/product-list/{productLine}")
    public String showProductList(
            @PathVariable("productLine") String productLine,
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "productCode", required = false) String productCode,
            Model model) {

        loadProductTable(productLine, page, search, model);

        if ("add".equalsIgnoreCase(modal)) {
            ProductDto form = new ProductDto();
            form.setProductLine(productLine);
            model.addAttribute("modalMode", "add");
            model.addAttribute("addForm", form);
        } else if ("update".equalsIgnoreCase(modal) && productCode != null) {
            try {
                ProductDto product = productApi.getProductByCode(productCode);
                if (product != null) {
                    model.addAttribute("modalMode", "update");
                    model.addAttribute("updateForm", product);
                } else {
                    model.addAttribute("pageError", "Unable to find product " + productCode + ".");
                }
            } catch (Exception ex) {
                model.addAttribute("pageError", productApi.extractError(ex, "Unable to fetch product details."));
            }
        } else if ("view".equalsIgnoreCase(modal) && productCode != null) {
            try {
                ProductDto product = productApi.getProductByCode(productCode);
                if (product != null) {
                    model.addAttribute("modalMode", "view");
                    model.addAttribute("viewProduct", product);
                } else {
                    model.addAttribute("pageError", "Unable to find product " + productCode + ".");
                }
            } catch (Exception ex) {
                model.addAttribute("pageError", productApi.extractError(ex, "Unable to fetch product details."));
            }
        }

        return "product/product-list";
    }

    @PostMapping("/product-list/{productLine}/add")
    public String addVehicle(
            @PathVariable("productLine") String productLine,
            @ModelAttribute("addForm") ProductDto addForm,
            BindingResult bindingResult,
            @RequestParam(name = "filterSearch", defaultValue = "") String filterSearch,
            @RequestParam(name = "filterPage", defaultValue = "0") int filterPage,
            Model model,
            RedirectAttributes redirectAttributes) {

        normalizeProductFields(addForm, productLine);
        if (bindingResult.hasErrors() || addForm.getQuantityInStock() == null
                || addForm.getBuyPrice() == null || addForm.getMsrp() == null) {
            return reopenAddModal(productLine, filterPage, filterSearch, addForm,
                    "Enter valid numeric values for Quantity, Buy Price, and MSRP.", model);
        }

        try {
            productApi.createProduct(addForm);
            redirectAttributes.addFlashAttribute("successMessage", "Vehicle added successfully!");
            redirectAttributes.addAttribute("productLine", productLine);
            redirectAttributes.addAttribute("search", filterSearch);
            redirectAttributes.addAttribute("page", 0);
            return "redirect:/product-list/{productLine}";
        } catch (Exception ex) {
            String message = productApi.extractError(ex, "Unable to add vehicle.");
            return reopenAddModal(productLine, filterPage, filterSearch, addForm, message, model);
        }
    }

    @PostMapping("/product-list/{productLine}/update")
    public String updateVehicle(
            @PathVariable("productLine") String productLine,
            @ModelAttribute("updateForm") ProductDto updateForm,
            BindingResult bindingResult,
            @RequestParam(name = "filterSearch", defaultValue = "") String filterSearch,
            @RequestParam(name = "filterPage", defaultValue = "0") int filterPage,
            Model model,
            RedirectAttributes redirectAttributes) {

        normalizeProductFields(updateForm, productLine);
        if (bindingResult.hasErrors() || updateForm.getProductCode().isEmpty()
                || updateForm.getQuantityInStock() == null || updateForm.getBuyPrice() == null
                || updateForm.getMsrp() == null) {
            return reopenUpdateModal(productLine, filterPage, filterSearch, updateForm,
                    "Enter valid product details and numeric pricing.", model);
        }

        try {
            productApi.updateProduct(updateForm.getProductCode(), updateForm);
            redirectAttributes.addFlashAttribute("successMessage", "Product updated successfully!");
            redirectAttributes.addAttribute("productLine", productLine);
            redirectAttributes.addAttribute("search", filterSearch);
            redirectAttributes.addAttribute("page", filterPage);
            return "redirect:/product-list/{productLine}";
        } catch (Exception ex) {
            String message = productApi.extractError(ex, "Unable to update product.");
            return reopenUpdateModal(productLine, filterPage, filterSearch, updateForm, message, model);
        }
    }

    private void loadProductTable(String productLine, int page, String search, Model model) {
        String cleanSearch = search == null ? "" : search.trim();
        int safePage = Math.max(0, page);
        List<ProductDto> products = List.of();
        int totalPages = 0;

        try {
            ProductPageDto data = productApi.getProductsByLine(productLine, safePage, PAGE_SIZE, cleanSearch);
            products = data.getRows();
            int rawTotalPages = data.getPage().getTotalPages();
            totalPages = Math.min(Math.max(0, rawTotalPages), 5);
        } catch (Exception ex) {
            model.addAttribute("pageError", "Failed to load products. Check backend connection at "
                    + productApi.getBackendUrl() + ".");
        }

        model.addAttribute("productLine", productLine);
        model.addAttribute("products", products);
        model.addAttribute("search", cleanSearch);
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", totalPages);
    }

    private String reopenAddModal(
            String productLine,
            int page,
            String search,
            ProductDto form,
            String message,
            Model model) {
        loadProductTable(productLine, page, search, model);
        form.setProductLine(productLine);
        model.addAttribute("modalMode", "add");
        model.addAttribute("addForm", form);
        model.addAttribute("addFormError", message);
        return "product/product-list";
    }

    private String reopenUpdateModal(
            String productLine,
            int page,
            String search,
            ProductDto form,
            String message,
            Model model) {
        loadProductTable(productLine, page, search, model);
        model.addAttribute("modalMode", "update");
        model.addAttribute("updateForm", form);
        model.addAttribute("updateFormError", message);
        return "product/product-list";
    }

    private void normalizeProductFields(ProductDto p, String fallbackLine) {
        p.setProductCode(trim(p.getProductCode()));
        p.setProductName(trim(p.getProductName()));
        String line = trim(p.getProductLine());
        p.setProductLine(line.isEmpty() ? fallbackLine : line);
        p.setProductScale(trim(p.getProductScale()));
        p.setProductVendor(trim(p.getProductVendor()));
        p.setProductDescription(trim(p.getProductDescription()));
    }

    private String trim(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
