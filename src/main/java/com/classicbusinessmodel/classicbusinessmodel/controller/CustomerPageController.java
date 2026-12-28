package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.dto.CustomerDetailsDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.CustomerDto;
import com.classicbusinessmodel.classicbusinessmodel.service.CustomerApiService;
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
 * Pure Spring MVC controller for Customer Management using typed CustomerDto and CustomerApiService.
 */
@Controller
public class CustomerPageController {

    private static final int RECORDS_PER_PAGE = 10;

    private final CustomerApiService customerApi;

    @Autowired
    public CustomerPageController(CustomerApiService customerApi) {
        this.customerApi = customerApi;
    }

    @GetMapping({"/customers", "/customer-list"})
    public String showCustomerList(
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {

        String cleanSearch = search == null ? "" : search.trim();
        List<CustomerDto> allCustomers = List.of();
        String pageError = null;

        try {
            allCustomers = customerApi.getCustomers(cleanSearch);
        } catch (Exception ex) {
            pageError = "Unable to load customers. Please check the backend server at "
                    + customerApi.getBackendUrl() + ".";
        }

        int totalItems = allCustomers.size();
        int totalPages = totalItems == 0 ? 0 : (int) Math.ceil((double) totalItems / RECORDS_PER_PAGE);
        int safePage = totalPages == 0 ? 0 : Math.max(0, Math.min(page, totalPages - 1));
        int fromIndex = Math.min(safePage * RECORDS_PER_PAGE, totalItems);
        int toIndex = Math.min(fromIndex + RECORDS_PER_PAGE, totalItems);

        model.addAttribute("customers", allCustomers.subList(fromIndex, toIndex));
        model.addAttribute("search", cleanSearch);
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("startIndex", fromIndex);
        if (pageError != null && !model.containsAttribute("pageError")) {
            model.addAttribute("pageError", pageError);
        }
        return "customer/customer-list";
    }

    @GetMapping("/customer-add")
    public String showCustomerAddForm(Model model) {
        model.addAttribute("custForm", new CustomerDto());
        return "customer/customer-add";
    }

    @PostMapping("/customer-add")
    public String createCustomer(
            @ModelAttribute("custForm") CustomerDto custForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors() || custForm.getCustomerNumber() == null || custForm.getCustomerNumber() <= 0) {
            model.addAttribute("formError", "Enter valid values for Customer Number, Sales Rep, and Credit Limit.");
            return "customer/customer-add";
        }
        normalizeCustomerFields(custForm);

        try {
            customerApi.createCustomer(custForm);
            redirectAttributes.addFlashAttribute("successMessage", "Customer added successfully!");
            return "redirect:/customer-list";
        } catch (Exception ex) {
            model.addAttribute("formError", customerApi.extractCustomerSaveError(ex, false));
            return "customer/customer-add";
        }
    }

    @GetMapping("/customer-update/{customerNumber}")
    public String showCustomerUpdateForm(
            @PathVariable("customerNumber") Integer customerNumber,
            Model model,
            RedirectAttributes redirectAttributes) {

        CustomerDto customer = customerApi.getCustomerForUpdate(customerNumber);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("pageError", "Unable to load customer details.");
            return "redirect:/customer-list";
        }
        model.addAttribute("customerNumber", customerNumber);
        model.addAttribute("custForm", customer);
        return "customer/customer-update";
    }

    @PostMapping("/customer-update/{customerNumber}")
    public String updateCustomer(
            @PathVariable("customerNumber") Integer customerNumber,
            @ModelAttribute("custForm") CustomerDto custForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("customerNumber", customerNumber);
            model.addAttribute("formError", "Invalid numeric value in Sales Rep Number or Credit Limit.");
            return "customer/customer-update";
        }
        normalizeCustomerFields(custForm);
        custForm.setCustomerNumber(customerNumber);

        try {
            customerApi.updateCustomer(customerNumber, custForm);
            redirectAttributes.addFlashAttribute("successMessage", "Customer updated successfully!");
            return "redirect:/customer-list";
        } catch (Exception ex) {
            model.addAttribute("customerNumber", customerNumber);
            model.addAttribute("formError", customerApi.extractCustomerSaveError(ex, true));
            return "customer/customer-update";
        }
    }

    @GetMapping("/customer-view/{customerNumber}")
    public String showCustomerDetails(
            @PathVariable("customerNumber") Integer customerNumber,
            Model model) {

        CustomerDetailsDto details = customerApi.getCustomerDetails(customerNumber);
        if (details == null || details.getCustomer() == null) {
            model.addAttribute("detailsFound", false);
            model.addAttribute("loadError", "Customer not found.");
            return "customer/customer-view";
        }

        model.addAttribute("detailsFound", true);
        model.addAttribute("customer", details.getCustomer());
        model.addAttribute("formattedCreditLimit", details.getFormattedCreditLimit());
        model.addAttribute("salesRep", details.getSalesRepresentative());
        model.addAttribute("orders", details.getResolvedOrders());
        model.addAttribute("payments", details.getResolvedPayments());
        return "customer/customer-view";
    }

    private void normalizeCustomerFields(CustomerDto c) {
        c.setCustomerName(trim(c.getCustomerName()));
        c.setContactFirstName(trim(c.getContactFirstName()));
        c.setContactLastName(trim(c.getContactLastName()));
        c.setPhone(trim(c.getPhone()));
        c.setAddressLine1(trim(c.getAddressLine1()));
        c.setAddressLine2(blankToNull(c.getAddressLine2()));
        c.setCity(trim(c.getCity()));
        c.setState(blankToNull(c.getState()));
        c.setPostalCode(blankToNull(c.getPostalCode()));
        c.setCountry(trim(c.getCountry()));
    }

    private String trim(String raw) {
        return raw == null ? "" : raw.trim();
    }

    private String blankToNull(String raw) {
        return raw == null || raw.isBlank() ? null : raw.trim();
    }
}
