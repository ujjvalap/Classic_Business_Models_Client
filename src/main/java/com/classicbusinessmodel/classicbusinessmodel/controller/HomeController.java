package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.dto.MemberDto;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Home dashboard controller showing all ClassicModels team modules.
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("projectName", "Classic Business Model");
        model.addAttribute("members", getMembers());
        return "index";
    }

    private List<MemberDto> getMembers() {
        return List.of(
                new MemberDto(
                        "Prachi",
                        "Order Management",
                        "Manage customer orders and order details.",
                        "fa-regular fa-rectangle-list",
                        "Prachi.png",
                        "/orders",
                        true),
                new MemberDto(
                        "Prerana",
                        "Customer Management",
                        "Manage customer information and profiles.",
                        "fa-solid fa-users",
                        "Prerana.png",
                        "/customer-list",
                        true),
                new MemberDto(
                        "Yash",
                        "Product Management",
                        "Manage products, prices and product details.",
                        "fa-solid fa-box",
                        "Yash.png",
                        "/products",
                        true),
                new MemberDto(
                        "Ujjval",
                        "Employee Management",
                        "Manage employees, job roles and details.",
                        "fa-solid fa-user-tie",
                        "Ujjval.png",
                        "/employees",
                        true),
                new MemberDto(
                        "Om",
                        "Office Management",
                        "Manage office locations and information.",
                        "fa-solid fa-building",
                        "Om.png",
                        "/offices",
                        true)
        );
    }
}
