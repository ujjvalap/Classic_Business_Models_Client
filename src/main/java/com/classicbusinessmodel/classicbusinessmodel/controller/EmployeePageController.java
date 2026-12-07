package com.classicbusinessmodel.classicbusinessmodel.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Frontend MVC controller forwarding UI requests directly to the external backend APIs.
 * Uses Map payloads directly so no duplicate Employee DTOs are needed on the frontend.
 */
@Controller
@RequestMapping("/employees")
public class EmployeePageController {

    private final RestClient restClient;
    private final String backendUrl;

    @Autowired
    public EmployeePageController(@Value("${app.backend.url:http://localhost:5000}") String backendUrl) {
        this(backendUrl, RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()));
    }

    EmployeePageController(String backendUrl, RestClient.Builder builder) {
        this.backendUrl = backendUrl.replaceAll("/+$", "");
        this.restClient = builder.baseUrl(this.backendUrl).build();
    }

    @GetMapping
    public String showEmployeeList(
            @RequestParam(name = "search", required = false, defaultValue = "") String search,
            @RequestParam(name = "page", required = false, defaultValue = "0") int page,
            @RequestParam(name = "size", required = false, defaultValue = "10") int size,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "editId", required = false) Integer editId,
            Model model) {

        loadEmployeePage(search, page, size, model);
        model.addAttribute("search", search);

        if ("add".equalsIgnoreCase(modal)) {
            model.addAttribute("modalMode", "add");
            model.addAttribute("isEdit", false);
            model.addAttribute("employee", new HashMap<String, Object>());
            loadDropdowns(model);
        } else if ("edit".equalsIgnoreCase(modal) && editId != null) {
            Map<String, Object> existing = getEmployee(editId);
            if (existing != null) {
                model.addAttribute("modalMode", "edit");
                model.addAttribute("isEdit", true);
                model.addAttribute("employee", existing);
                loadDropdowns(model);
            }
        }
        return "employee/employee-list";
    }

    @PostMapping("/save")
    public String saveOrUpdateEmployee(
            @RequestParam Map<String, String> params,
            @RequestParam(name = "search", required = false, defaultValue = "") String search,
            @RequestParam(name = "page", required = false, defaultValue = "0") int page,
            @RequestParam(name = "size", required = false, defaultValue = "10") int size,
            RedirectAttributes redirectAttributes) {

        Integer employeeNumber = parseNullableInt(params.get("employeeNumber"));
        boolean isUpdate = employeeNumber != null;

        Map<String, Object> payload = new HashMap<>();
        payload.put("firstName", params.get("firstName"));
        payload.put("lastName", params.get("lastName"));
        payload.put("jobTitle", params.get("jobTitle"));
        payload.put("email", params.get("email"));
        payload.put("extension", params.get("extension"));
        payload.put("officeCode", params.get("officeCode"));
        payload.put("managerNumber", parseNullableInt(params.get("managerNumber")));

        try {
            if (isUpdate) {
                payload.put("employeeNumber", employeeNumber);
                restClient.put()
                        .uri("/api/v1/employees/{id}", employeeNumber)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity();
            } else {
                restClient.post()
                        .uri("/api/v1/employees/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity();
            }
            redirectAttributes.addFlashAttribute("toastType", isUpdate ? "info" : "success");
            redirectAttributes.addFlashAttribute("statusMessage",
                    "Employee " + (isUpdate ? "updated successfully!" : "added successfully!"));
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("toastType", "info");
            redirectAttributes.addFlashAttribute("statusMessage",
                    "Could not reach backend at " + backendUrl + ".");
        }

        redirectAttributes.addAttribute("search", search);
        redirectAttributes.addAttribute("page", isUpdate ? page : 0);
        redirectAttributes.addAttribute("size", size);
        return "redirect:/employees";
    }

    @GetMapping("/view/{id}")
    public String viewEmployeeDetails(@PathVariable("id") Integer id,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        Map<String, Object> employee = getEmployee(id);
        if (employee == null) {
            redirectAttributes.addFlashAttribute("toastType", "info");
            redirectAttributes.addFlashAttribute("statusMessage", "Employee #" + id + " was not found.");
            return "redirect:/employees";
        }
        model.addAttribute("employee", employee);
        return "employee/employee-details";
    }

    @SuppressWarnings("unchecked")
    private void loadEmployeePage(String search, int page, int size, Model model) {
        try {
            Map<String, Object> response = restClient.get()
                    .uri(uriBuilder -> {
                        var uri = uriBuilder.path("/api/v1/employees/get-all")
                                .queryParam("page", page)
                                .queryParam("size", size);
                        if (search != null && !search.isBlank()) {
                            uri.queryParam("keyword", search.trim());
                        }
                        return uri.build();
                    })
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });

            if (response != null) {
                Object contentObj = response.get("content");
                Map<String, Object> pageMeta = response.get("page") instanceof Map<?, ?> meta
                        ? (Map<String, Object>) meta
                        : response;
                model.addAttribute("employeeList", contentObj instanceof List<?> list ? list : List.of());
                model.addAttribute("page", toInt(pageMeta.get("number"), page));
                model.addAttribute("size", toInt(pageMeta.get("size"), size));
                model.addAttribute("totalPages", Math.max(1, toInt(pageMeta.get("totalPages"), 1)));
                return;
            }
        } catch (Exception ignored) {
            // Show empty table cleanly if backend is offline
        }
        model.addAttribute("employeeList", List.of());
        model.addAttribute("page", 0);
        model.addAttribute("size", size);
        model.addAttribute("totalPages", 1);
    }

    private Map<String, Object> getEmployee(Integer id) {
        try {
            return restClient.get()
                    .uri("/api/v1/employees/{id}", id)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (Exception ex) {
            return null;
        }
    }

    private void loadDropdowns(Model model) {
        model.addAttribute("offices", getList("/api/offices"));
        model.addAttribute("managers", getList("/api/v1/employees/managers"));
    }

    private List<Map<String, Object>> getList(String path) {
        try {
            List<Map<String, Object>> result = restClient.get()
                    .uri(path)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return result != null ? result : List.of();
        } catch (Exception ex) {
            return List.of();
        }
    }

    private Integer parseNullableInt(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private int toInt(Object val, int fallback) {
        return val instanceof Number num ? num.intValue() : fallback;
    }
}
