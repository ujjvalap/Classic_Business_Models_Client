package com.classicbusinessmodel.classicbusinessmodel;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Model model) {

        model.addAttribute("projectName", "Classic Business Model");
        model.addAttribute("members", getMembers());

        return "index";
    }

    // Team members list
    private List<Member> getMembers() {

        Member member1 = new Member(
                "Prachi",
                "Order Management",
                "Manage customer orders and order details.",
                "fa-regular fa-rectangle-list",
                "ananya.png",
                "/orders",
//        if You Add the Route So You can change the Flase to True
                false
        );

        Member member2 = new Member(
                "Prerana",
                "Customer Management",
                "Manage customer information and profiles.",
                "fa-solid fa-users",
                "rohan.png",
                "/customers",
//           if You Add the Route So You can change the Flase to True
                false
        );

        Member member3 = new Member(
                "Yash",
                "Product Management",
                "Manage products, prices and product details.",
                "fa-solid fa-box",
                "priya.png",
                "/products",
//        if You Add the Route So You can change the Flase to True
                false

        );

        Member member4 = new Member(
                "Ujjval",
                "Employee Management",
                "Manage employees, job roles and details.",
                "fa-solid fa-user-tie",
                "arjun.png",
                "/employees",
//        if You Add the Route So You can change the Flase to True
                false
        );

        Member member5 = new Member(
                "Om",
                "Office Management",
                "Manage office locations and information.",
                "fa-solid fa-building",
                "neha.png",
                "/offices",
//        if You Add the Route So You can change the Flase to True
                false

        );

        return List.of(member1, member2, member3, member4, member5);
    }
}
