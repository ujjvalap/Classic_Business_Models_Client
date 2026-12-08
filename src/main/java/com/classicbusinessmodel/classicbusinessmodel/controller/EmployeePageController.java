package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Pure Java + Thymeleaf MVC controller connecting Employee UI actions through
 * the centralized api package.
 */
@Controller
@RequestMapping("/employees")
public class EmployeePageController {

    private static final int DEFAULT_PAGE_SIZE = 5;
    private static final int MAX_PAGE_SIZE = 50;

    private final RestClient restClient;
    private final String backendUrl;

    @Autowired
    public EmployeePageController(BackendApiClient apiClient) {
        this.restClient = apiClient.restClient();
        this.backendUrl = apiClient.getBackendUrl();
    }

    @GetMapping
    public String showEmployeeList(
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "5") int size,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "editId", required = false) Integer editId,
            Model model) {

        int safeSize = clampSize(size);
        loadEmployeePage(search, page, safeSize, model);
        model.addAttribute("search", search);

        if ("add".equalsIgnoreCase(modal)) {
            openModal(model, new HashMap<>(), false, null);
        } else if ("edit".equalsIgnoreCase(modal) && editId != null) {
            Map<String, Object> existing = getEmployee(editId);
            if (existing != null) {
                openModal(model, existing, true, editId);
            } else {
                model.addAttribute("toastType", "info");
                model.addAttribute("statusMessage", "Employee #" + editId + " was not found.");
            }
        }
        return "employee/employee-list";
    }

    @PostMapping("/save")
    public String saveOrUpdateEmployee(
            @RequestParam Map<String, String> params,
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "5") int size,
            RedirectAttributes redirectAttributes) {

        int safeSize = clampSize(size);
        Integer empNo = parseInt(params.get("employeeNumber"));
        boolean isUpdate = empNo != null;

        String rawOffice = firstNonBlankParam(params, "officeInput", "officeCode");
        String resolvedOfficeCode = resolveOfficeCode(rawOffice);
        if (rawOffice != null && resolvedOfficeCode == null) {
            return redirectWithNotice(redirectAttributes, search, page, safeSize,
                    "Office '" + rawOffice + "' was not found. Click the Office field to pick a valid office.");
        }

        String rawManager = firstNonBlankParam(params, "managerInput", "managerNumber");
        boolean explicitNoManager = rawManager != null
                && ("no manager".equalsIgnoreCase(rawManager) || "none".equalsIgnoreCase(rawManager));
        Integer resolvedManagerNum = explicitNoManager ? null : resolveManagerNumber(rawManager);
        if (rawManager != null && !explicitNoManager && resolvedManagerNum == null) {
            return redirectWithNotice(redirectAttributes, search, page, safeSize,
                    "Manager '" + rawManager + "' was not found. Click Reports To to pick an existing manager.");
        }
        if (isUpdate && Objects.equals(resolvedManagerNum, empNo)) {
            return redirectWithNotice(redirectAttributes, search, page, safeSize,
                    "An employee cannot report to themselves. Please choose a different manager.");
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("firstName", text(params.get("firstName")));
        payload.put("lastName", text(params.get("lastName")));
        payload.put("jobTitle", text(params.get("jobTitle")));
        payload.put("email", text(params.get("email")));
        payload.put("extension", text(params.get("extension")));
        payload.put("officeCode", resolvedOfficeCode);
        payload.put("managerNumber", resolvedManagerNum);

        try {
            if (isUpdate) {
                payload.put("employeeNumber", empNo);
                restClient.put().uri("/api/v1/employees/{id}", empNo)
                        .contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().toBodilessEntity();
            } else {
                restClient.post().uri("/api/v1/employees/add")
                        .contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().toBodilessEntity();
            }
            redirectAttributes.addFlashAttribute("toastType", isUpdate ? "info" : "success");
            redirectAttributes.addFlashAttribute("statusMessage",
                    "Employee " + (isUpdate ? "updated successfully!" : "added successfully!"));
        } catch (RestClientResponseException ex) {
            return redirectWithNotice(redirectAttributes, search, page, safeSize, extractBackendError(ex));
        } catch (Exception ex) {
            return redirectWithNotice(redirectAttributes, search, page, safeSize,
                    "Could not reach backend at " + backendUrl + ".");
        }

        redirectAttributes.addAttribute("search", search);
        redirectAttributes.addAttribute("page", isUpdate ? page : 0);
        redirectAttributes.addAttribute("size", safeSize);
        return "redirect:/employees";
    }

    @GetMapping("/view/{id}")
    public String viewEmployeeDetails(@PathVariable("id") Integer id, Model model,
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

    private String redirectWithNotice(
            RedirectAttributes redirectAttributes, String search, int page, int size, String message) {
        redirectAttributes.addFlashAttribute("toastType", "info");
        redirectAttributes.addFlashAttribute("statusMessage", message);
        redirectAttributes.addAttribute("search", search);
        redirectAttributes.addAttribute("page", page);
        redirectAttributes.addAttribute("size", size);
        return "redirect:/employees";
    }

    @SuppressWarnings("unchecked")
    private void loadEmployeePage(String search, int page, int size, Model model) {
        int safePage = Math.max(0, page);
        try {
            Map<String, Object> res = restClient.get()
                    .uri(u -> {
                        var b = u.path("/api/v1/employees/get-all").queryParam("page", safePage).queryParam("size",
                                size);
                        if (search != null && !search.isBlank())
                            b.queryParam("keyword", search.trim());
                        return b.build();
                    })
                    .accept(MediaType.APPLICATION_JSON).retrieve().body(Map.class);

            if (res != null) {
                List<?> rows = res.get("content") instanceof List<?> list ? list : List.of();
                Map<String, Object> meta = res.get("page") instanceof Map<?, ?> m ? (Map<String, Object>) m : res;
                model.addAttribute("employeeList", rows.size() > size ? rows.subList(0, size) : rows);
                model.addAttribute("page", toInt(meta.get("number"), safePage));
                model.addAttribute("size", size);
                model.addAttribute("totalPages", Math.max(1, toInt(meta.get("totalPages"), 1)));
                return;
            }
        } catch (Exception ex) {
            model.addAttribute("backendError", "Could not load data from backend at " + backendUrl + ".");
        }

        model.addAttribute("employeeList", List.of());
        model.addAttribute("page", 0);
        model.addAttribute("size", size);
        model.addAttribute("totalPages", 1);
    }

    private void openModal(Model model, Map<String, Object> emp, boolean isEdit, Integer editId) {
        model.addAttribute("modalMode", isEdit ? "edit" : "add");
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("employee", emp);
        model.addAttribute("offices", getList("/api/offices"));
        model.addAttribute("managers", fetchManagers(editId));
        model.addAttribute("jobTitles", fetchJobTitles(emp));
    }

    private String resolveOfficeCode(String officeInput) {
        String clean = text(officeInput);
        if (clean == null)
            return null;

        List<Map<String, Object>> offices = getList("/api/offices");
        for (Map<String, Object> office : offices) {
            String code = text(office.get("officeCode"));
            String city = text(office.get("city"));
            if ((code != null && clean.equalsIgnoreCase(code)) || (city != null && clean.equalsIgnoreCase(city))) {
                return code != null ? code : clean;
            }
        }
        return offices.isEmpty() ? clean : null;
    }

    private Integer resolveManagerNumber(String managerInput) {
        String clean = text(managerInput);
        if (clean == null)
            return null;

        Integer numeric = parseInt(clean);
        if (numeric != null)
            return numeric;

        for (Map<String, Object> mgr : fetchManagers(null)) {
            if (clean.equalsIgnoreCase(text(mgr.get("displayName")))) {
                return firstInt(mgr, "employeeNumber");
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private String extractBackendError(RestClientResponseException ex) {
        try {
            Map<String, Object> body = ex.getResponseBodyAs(Map.class);
            if (body != null) {
                if (body.get("errors") instanceof Map<?, ?> errors && !errors.isEmpty()) {
                    String details = errors.values().stream()
                            .map(String::valueOf)
                            .collect(Collectors.joining(", "));
                    return "Validation failed: " + details;
                }
                String msg = text(body.get("message"));
                if (msg != null)
                    return msg;
            }
        } catch (Exception ignored) {
        }
        String raw = text(ex.getResponseBodyAsString());
        if (raw != null && !raw.startsWith("<") && raw.length() <= 200) {
            return raw;
        }
        return "Backend error (" + ex.getStatusCode().value() + ") while saving employee.";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getEmployee(Integer id) {
        try {
            Map<String, Object> res = restClient.get()
                    .uri("/api/v1/employees/{id}", id).accept(MediaType.APPLICATION_JSON).retrieve().body(Map.class);
            if (res != null && res.get("data") instanceof Map<?, ?> data)
                res = (Map<String, Object>) data;
            if (res == null)
                return null;

            Map<String, Object> emp = new HashMap<>(res);
            if (text(emp.get("officeCity")) == null && text(emp.get("officeCode")) != null) {
                String officeCode = text(emp.get("officeCode"));
                getList("/api/offices").stream()
                        .filter(o -> officeCode.equalsIgnoreCase(text(o.get("officeCode"))))
                        .findFirst()
                        .ifPresent(o -> emp.put("officeCity", text(o.get("city"))));
            }
            if (emp.get("managerNumber") == null && emp.get("reportsTo") != null) {
                Integer r = parseInt(String.valueOf(emp.get("reportsTo")));
                if (r != null)
                    emp.put("managerNumber", r);
            }
            if (text(emp.get("managerName")) == null && emp.get("managerNumber") != null) {
                Integer mgrNo = parseInt(String.valueOf(emp.get("managerNumber")));
                fetchManagers(null).stream()
                        .filter(m -> Objects.equals(m.get("employeeNumber"), mgrNo))
                        .findFirst()
                        .ifPresent(m -> emp.put("managerName", m.get("displayName")));
            }
            return emp;
        } catch (Exception ex) {
            return null;
        }
    }

    private List<Map<String, Object>> fetchManagers(Integer excludeId) {
        List<Map<String, Object>> raw = getList("/api/v1/employees/managers");
        if (raw.isEmpty())
            raw = getList("/api/v1/employees/get-all?page=0&size=50");

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> item : raw) {
            Integer id = firstInt(item, "employeeNumber", "id", "managerId");
            if (id == null || Objects.equals(id, excludeId))
                continue;

            String first = text(item.get("firstName"));
            String last = text(item.get("lastName"));
            String name = (first != null && last != null) ? first + " " + last : (first != null ? first : last);
            if (name == null)
                name = firstText(item, "managerName", "fullName", "name");
            if (name != null)
                result.add(Map.of("employeeNumber", id, "displayName", name));
        }
        return result;
    }

    private List<String> fetchJobTitles(Map<String, Object> emp) {
        Set<String> titles = new LinkedHashSet<>();
        for (Map<String, Object> row : getList("/api/v1/employees/get-all?page=0&size=100")) {
            String title = text(row.get("jobTitle"));
            if (title != null)
                titles.add(title);
        }
        String current = text(emp.get("jobTitle"));
        if (current != null)
            titles.add(current);
        return new ArrayList<>(titles);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getList(String path) {
        try {
            Object body = restClient.get().uri(path).accept(MediaType.APPLICATION_JSON).retrieve().body(Object.class);
            if (body instanceof Map<?, ?> m)
                body = m.containsKey("content") ? m.get("content") : m.get("data");
            if (!(body instanceof List<?> list))
                return List.of();
            List<Map<String, Object>> rows = new ArrayList<>();
            for (Object o : list)
                if (o instanceof Map<?, ?> m)
                    rows.add((Map<String, Object>) m);
            return rows;
        } catch (Exception ex) {
            return List.of();
        }
    }

    private int clampSize(int size) {
        if (size <= 0)
            return DEFAULT_PAGE_SIZE;
        return Math.min(size, MAX_PAGE_SIZE);
    }

    private String firstNonBlankParam(Map<String, String> params, String... keys) {
        for (String k : keys) {
            String val = text(params.get(k));
            if (val != null)
                return val;
        }
        return null;
    }

    private Integer firstInt(Map<String, Object> map, String... keys) {
        for (String k : keys) {
            Integer v = parseInt(map.get(k) != null ? String.valueOf(map.get(k)) : null);
            if (v != null)
                return v;
        }
        return null;
    }

    private String firstText(Map<String, Object> map, String... keys) {
        for (String k : keys) {
            String v = text(map.get(k));
            if (v != null)
                return v;
        }
        return null;
    }

    private String text(Object val) {
        if (val == null)
            return null;
        String s = String.valueOf(val).trim();
        return s.isEmpty() || "null".equalsIgnoreCase(s) ? null : s;
    }

    private Integer parseInt(String val) {
        try {
            return val == null || val.isBlank() ? null : Integer.valueOf(val.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private int toInt(Object val, int fallback) {
        return val instanceof Number n ? n.intValue() : fallback;
    }
}
