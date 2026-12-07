package com.classicbusinessmodel.classicbusinessmodel.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java + Thymeleaf MVC controller connecting UI routes to the external backend APIs.
 */
@Controller
@CrossOrigin(originPatterns = "*")
@RequestMapping("/employees")
public class EmployeePageController {

    private static final int PAGE_SIZE = 5;
    private static final List<String> DEFAULT_JOB_TITLES = List.of(
            "President", "VP Sales", "VP Marketing",
            "Sales Manager (NA)", "Sales Manager", "Sales Rep", "Sales Representative", "Office Manager"
    );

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
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "editId", required = false) Integer editId,
            Model model) {

        loadEmployeePage(search, page, model);
        model.addAttribute("search", search);

        if ("add".equalsIgnoreCase(modal)) {
            Map<String, Object> blank = new HashMap<>();
            model.addAttribute("modalMode", "add");
            model.addAttribute("isEdit", false);
            model.addAttribute("employee", blank);
            loadDropdowns(model, blank, null);
        } else if ("edit".equalsIgnoreCase(modal) && editId != null) {
            Map<String, Object> existing = getEmployee(editId);
            if (existing != null) {
                model.addAttribute("modalMode", "edit");
                model.addAttribute("isEdit", true);
                model.addAttribute("employee", existing);
                loadDropdowns(model, existing, editId);
            }
        }
        return "employee/employee-list";
    }

    @PostMapping("/save")
    public String saveOrUpdateEmployee(
            @RequestParam Map<String, String> params,
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            RedirectAttributes redirectAttributes) {

        Integer empNo = parseInt(params.get("employeeNumber"));
        boolean isUpdate = empNo != null;

        Map<String, Object> payload = new HashMap<>();
        payload.put("firstName", params.get("firstName"));
        payload.put("lastName", params.get("lastName"));
        payload.put("jobTitle", params.get("jobTitle"));
        payload.put("email", params.get("email"));
        payload.put("extension", params.get("extension"));
        payload.put("officeCode", params.get("officeCode"));
        payload.put("managerNumber", parseInt(params.get("managerNumber")));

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
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("toastType", "info");
            redirectAttributes.addFlashAttribute("statusMessage", "Could not reach backend at " + backendUrl + ".");
        }

        redirectAttributes.addAttribute("search", search);
        redirectAttributes.addAttribute("page", isUpdate ? page : 0);
        redirectAttributes.addAttribute("size", PAGE_SIZE);
        return "redirect:/employees";
    }

    @GetMapping("/view/{id}")
    public String viewEmployeeDetails(@PathVariable("id") Integer id, Model model, RedirectAttributes redirectAttributes) {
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
    private void loadEmployeePage(String search, int page, Model model) {
        try {
            Map<String, Object> res = restClient.get()
                    .uri(u -> {
                        var b = u.path("/api/v1/employees/get-all").queryParam("page", page).queryParam("size", PAGE_SIZE);
                        if (search != null && !search.isBlank()) b.queryParam("keyword", search.trim());
                        return b.build();
                    })
                    .accept(MediaType.APPLICATION_JSON).retrieve().body(Map.class);

            if (res != null) {
                List<?> rows = res.get("content") instanceof List<?> list ? list : List.of();
                Map<String, Object> meta = res.get("page") instanceof Map<?, ?> m ? (Map<String, Object>) m : res;
                model.addAttribute("employeeList", rows.size() > PAGE_SIZE ? rows.subList(0, PAGE_SIZE) : rows);
                model.addAttribute("page", toInt(meta.get("number"), page));
                model.addAttribute("size", PAGE_SIZE);
                model.addAttribute("totalPages", Math.max(1, toInt(meta.get("totalPages"), 1)));
                return;
            }
        } catch (Exception ignored) { }

        model.addAttribute("employeeList", List.of());
        model.addAttribute("page", 0);
        model.addAttribute("size", PAGE_SIZE);
        model.addAttribute("totalPages", 1);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getEmployee(Integer id) {
        try {
            Map<String, Object> res = restClient.get()
                    .uri("/api/v1/employees/{id}", id).accept(MediaType.APPLICATION_JSON).retrieve().body(Map.class);
            if (res != null && res.get("data") instanceof Map<?, ?> data) res = (Map<String, Object>) data;
            if (res == null) return null;

            Map<String, Object> emp = new HashMap<>(res);
            if (emp.get("managerNumber") == null && emp.get("reportsTo") != null) {
                emp.put("managerNumber", toIntObj(emp.get("reportsTo")));
            }
            if (text(emp.get("managerName")) == null && emp.get("managerNumber") != null) {
                Integer mgrNo = toIntObj(emp.get("managerNumber"));
                fetchManagers(null).stream()
                        .filter(m -> Objects.equals(toIntObj(m.get("employeeNumber")), mgrNo))
                        .findFirst()
                        .ifPresent(m -> emp.put("managerName", m.get("displayName")));
            }
            return emp;
        } catch (Exception ex) {
            return null;
        }
    }

    private void loadDropdowns(Model model, Map<String, Object> emp, Integer excludeId) {
        List<Map<String, Object>> offices = getList("/api/offices");
        List<Map<String, Object>> managers = fetchManagers(excludeId);

        String city = text(emp.get("officeCity"));
        if (text(emp.get("officeCode")) == null && city != null) {
            offices.stream().filter(o -> city.equalsIgnoreCase(text(o.get("city")))).findFirst()
                    .ifPresent(o -> emp.put("officeCode", o.get("officeCode")));
        }

        String mgrName = text(emp.get("managerName"));
        if (emp.get("managerNumber") == null && mgrName != null) {
            managers.stream().filter(m -> mgrName.equalsIgnoreCase(text(m.get("displayName")))).findFirst()
                    .ifPresent(m -> emp.put("managerNumber", m.get("employeeNumber")));
        }

        String title = text(emp.get("jobTitle"));
        List<String> titles = (title == null || DEFAULT_JOB_TITLES.contains(title))
                ? DEFAULT_JOB_TITLES : appendTitle(title);

        model.addAttribute("offices", offices);
        model.addAttribute("managers", managers);
        model.addAttribute("jobTitles", titles);
    }

    private List<String> appendTitle(String extra) {
        List<String> list = new ArrayList<>(DEFAULT_JOB_TITLES);
        list.add(extra);
        return list;
    }

    private List<Map<String, Object>> fetchManagers(Integer excludeId) {
        List<Map<String, Object>> raw = getList("/api/v1/employees/managers");
        if (raw.isEmpty()) {
            raw = getList("/api/v1/employees/get-all?page=0&size=50");
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> item : raw) {
            Integer id = firstInt(item, "employeeNumber", "id", "managerId");
            if (id == null || Objects.equals(id, excludeId)) continue;

            String name = joinName(text(item.get("firstName")), text(item.get("lastName")));
            if (name == null) name = firstText(item, "managerName", "fullName", "name");
            if (name == null) name = "Manager #" + id;

            result.add(Map.of("employeeNumber", id, "displayName", name));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getList(String path) {
        try {
            Object body = restClient.get().uri(path).accept(MediaType.APPLICATION_JSON).retrieve().body(Object.class);
            if (body instanceof Map<?, ?> m) {
                body = m.containsKey("content") ? m.get("content") : m.get("data");
            }
            if (!(body instanceof List<?> list)) return List.of();
            List<Map<String, Object>> rows = new ArrayList<>();
            for (Object o : list) if (o instanceof Map<?, ?> m) rows.add((Map<String, Object>) m);
            return rows;
        } catch (Exception ex) {
            return List.of();
        }
    }

    private Integer firstInt(Map<String, Object> map, String... keys) {
        for (String k : keys) {
            Integer v = toIntObj(map.get(k));
            if (v != null) return v;
        }
        return null;
    }

    private String firstText(Map<String, Object> map, String... keys) {
        for (String k : keys) {
            String v = text(map.get(k));
            if (v != null) return v;
        }
        return null;
    }

    private String joinName(String first, String last) {
        if (first != null && last != null) return first + " " + last;
        return first != null ? first : last;
    }

    private String text(Object val) {
        if (val == null) return null;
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

    private Integer toIntObj(Object val) {
        return val instanceof Number n ? n.intValue() : (val instanceof String s ? parseInt(s) : null);
    }

    private int toInt(Object val, int fallback) {
        return val instanceof Number n ? n.intValue() : fallback;
    }
}
