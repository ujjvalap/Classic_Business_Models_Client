
package com.classicbusinessmodel.classicbusinessmodel.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CustomerPageController {

    @GetMapping({"/customers", "/customer-list"})
    public String showCustomerList() {

        return "customer/customer-list";
    }
    @GetMapping("/customer-add")
    public String showCustomerAddForm() {
        return "customer/customer-add";
    }

    @GetMapping("/customer-update/{customerNumber}")
    public String showCustomerUpdateForm() {
        return "customer/customer-update";
    }

    @GetMapping("/customer-view/{customerNumber}")
    public String showCustomerDetails() {
        return "customer/customer-view";
    }
}
