package com.classicbusinessmodel.classicbusinessmodel.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Serves the Employee HTML pages.
 *
 * <p>All Employee backend operations (list, search, pagination, add, edit, view,
 * offices, managers) execute cleanly from inline JavaScript via {@code /api/**}.
 */
@Controller
public class EmployeePageController {

    /** Renders the Employee management page. */
    @GetMapping("/employees")
    public String showEmployeeList(
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "5") int size,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "editId", required = false) Integer editId,
            Model model) {

        model.addAttribute("search", search.trim());
        model.addAttribute("page", Math.max(0, page));
        model.addAttribute("size", Math.max(1, size));
        model.addAttribute("modalMode", modal);
        model.addAttribute("editId", editId);
        return "employee/employee-list";
    }

    /** Renders the Employee details view page for one employee ID. */
    @GetMapping("/employees/view/{id}")
    public String viewEmployeeDetails(@PathVariable("id") Integer id, Model model) {
        model.addAttribute("employeeId", id);
        return "employee/employee-details";
    }
}
