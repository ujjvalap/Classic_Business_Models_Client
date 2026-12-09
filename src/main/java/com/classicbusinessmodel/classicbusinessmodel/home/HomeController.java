package com.classicbusinessmodel.classicbusinessmodel.home;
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
                "Prachi.png",
                "/orders",
//        if You Add the Route So You can change the Flase to True
                true
        );

        Member member2 = new Member(
                "Prerana",
                "Customer Management",
                "Manage customer information and profiles.",
                "fa-solid fa-users",
                "Prerana.png",
                "/customer-list",
//           if You Add the Route So You can change the Flase to True
                true
        );

        Member member3 = new Member(
                "Yash",
                "Product Management",
                "Manage products, prices and product details.",
                "fa-solid fa-box",
                "Yash.png",
                "/products",
//        if You Add the Route So You can change the Flase to True
                true

        );

        Member member4 = new Member(
                "Ujjval",
                "Employee Management",
                "Manage employees, job roles and details.",
                "fa-solid fa-user-tie",
                "Ujjval.png",
                "/employees",
//        if You Add the Route So You can change the Flase to True
                true
        );

        Member member5 = new Member(
                "Om",
                "Office Management",
                "Manage office locations and information.",
                "fa-solid fa-building",
                "Om.png",
                "/offices",
//        if You Add the Route So You can change the Flase to True
                true

        );

        return List.of(member1, member2, member3, member4, member5);
    }
}
