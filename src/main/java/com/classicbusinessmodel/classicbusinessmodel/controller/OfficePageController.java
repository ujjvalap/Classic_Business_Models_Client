package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/offices")
public class OfficePageController {

    private final RestClient restClient;
    private final String backendUrl;

    @Autowired
    public OfficePageController(BackendApiClient apiClient) {
        this.backendUrl = apiClient.getBackendUrl();
        this.restClient = apiClient.restClient();
    }

    @GetMapping
    public String showOfficePage(
            @RequestParam(name = "search", required = false, defaultValue = "") String search,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "editCode", required = false) String editCode,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            Model model) {

        List<Map<String, Object>> offices = fetchOffices();
        List<Map<String, Object>> filtered = new ArrayList<>();
        String keyword = search.trim().toLowerCase();
        for (Map<String, Object> office : offices) {
            String searchable = String.join(" ",
                    value(office, "officeCode"), value(office, "city"), value(office, "phone"),
                    value(office, "country"), value(office, "territory"));
            if (keyword.isEmpty() || searchable.toLowerCase().contains(keyword)) {
                filtered.add(office);
            }
        }
        if (size != 5 && size != 10 && size != 20 && size != 50) size = 10;
        int totalItems = filtered.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / size));
        page = Math.max(0, Math.min(page, totalPages - 1));
        int fromIndex = Math.min(page * size, totalItems);
        int toIndex = Math.min(fromIndex + size, totalItems);

        model.addAttribute("officeList", filtered.subList(fromIndex, toIndex));
        model.addAttribute("search", search);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalItems", totalItems);
        model.addAttribute("startItem", totalItems == 0 ? 0 : fromIndex + 1);
        model.addAttribute("endItem", toIndex);
        model.addAttribute("backendAvailable", offices != null);

        if ("view".equalsIgnoreCase(modal) && editCode != null) {
            Map<String, Object> office = fetchOffice(editCode);
            if (office == null) {
                office = findOfficeByCode(offices, editCode);
            }
            if (office != null) {
                List<Map<String, Object>> officeEmployees = fetchEmployeesByOffice(office);
                model.addAttribute("modalMode", "view");
                model.addAttribute("isView", true);
                model.addAttribute("office", office);
                model.addAttribute("officeEmployees", officeEmployees);
                model.addAttribute("employeeCount", officeEmployees.size());
            }
        } else if ("add".equalsIgnoreCase(modal)) {
            model.addAttribute("modalMode", "add");
            model.addAttribute("isEdit", false);
            model.addAttribute("office", new LinkedHashMap<String, Object>());
        } else if ("edit".equalsIgnoreCase(modal) && editCode != null) {
            Map<String, Object> office = fetchOffice(editCode);
            if (office != null) {
                model.addAttribute("modalMode", "edit");
                model.addAttribute("isEdit", true);
                model.addAttribute("office", office);
            }
        }
        return "office/office-list";
    }

    @PostMapping("/save")
    public String saveOffice(@RequestParam Map<String, String> params,
                             RedirectAttributes redirectAttributes) {
        boolean isEdit = "true".equalsIgnoreCase(params.get("isEdit"));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("officeCode", params.get("officeCode"));
        payload.put("city", params.get("city"));
        payload.put("phone", params.get("phone"));
        payload.put("addressLine1", params.get("addressLine1"));
        payload.put("addressLine2", blankToNull(params.get("addressLine2")));
        payload.put("state", blankToNull(params.get("state")));
        payload.put("country", params.get("country"));
        payload.put("postalCode", params.get("postalCode"));
        payload.put("territory", params.get("territory"));

        try {
            if (isEdit) {
                restClient.put().uri("/api/offices/{officeCode}", params.get("officeCode"))
                        .contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().toBodilessEntity();
            } else {
                restClient.post().uri("/api/offices")
                        .contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().toBodilessEntity();
            }
            redirectAttributes.addFlashAttribute("toastType", "success");
            redirectAttributes.addFlashAttribute("statusMessage",
                    isEdit ? "Office updated successfully!" : "Office added successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("toastType", "error");
            redirectAttributes.addFlashAttribute("statusMessage",
                    "Could not save office. Check required fields or backend connection at " + backendUrl + ".");
        }
        return "redirect:/offices";
    }

    private List<Map<String, Object>> fetchOffices() {
        try {
            List<Map<String, Object>> result = restClient.get().uri("/api/offices")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve().body(new ParameterizedTypeReference<>() {});
            return result == null ? List.of() : result;
        } catch (Exception ex) {
            return List.of();
        }
    }

    private Map<String, Object> fetchOffice(String officeCode) {
        try {
            return restClient.get().uri("/api/offices/{officeCode}", officeCode)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve().body(new ParameterizedTypeReference<>() {});
        } catch (Exception ex) {
            return null;
        }
    }

    private Map<String, Object> findOfficeByCode(List<Map<String, Object>> offices, String officeCode) {
        if (officeCode == null) {
            return null;
        }
        String target = officeCode.trim();
        for (Map<String, Object> office : offices) {
            if (target.equalsIgnoreCase(value(office, "officeCode").trim())) {
                return office;
            }
        }
        return null;
    }

    /** Loads all employees assigned to the selected office. */
    private List<Map<String, Object>> fetchEmployeesByOffice(Map<String, Object> office) {
        String targetCode = value(office, "officeCode").trim();
        String targetCity = value(office, "city").trim();
        List<Map<String, Object>> allEmployees = fetchAllEmployees();
        if (allEmployees.isEmpty() && office.get("employees") instanceof List<?> embedded) {
            return castMapList(embedded);
        }
        List<Map<String, Object>> matched = new ArrayList<>();
        for (Map<String, Object> employee : allEmployees) {
            if (belongsToOffice(employee, targetCode, targetCity)) {
                matched.add(employee);
            }
        }
        return matched;
    }

    private boolean belongsToOffice(Map<String, Object> employee, String targetCode, String targetCity) {
        Map<String, Object> nestedOffice = asMap(employee.get("office"));
        String empCode = firstNonBlank(value(employee, "officeCode"), value(nestedOffice, "officeCode"));
        if (!empCode.isEmpty() && !targetCode.isEmpty()) {
            return empCode.equalsIgnoreCase(targetCode);
        }
        String empCity = firstNonBlank(value(employee, "officeCity"), value(nestedOffice, "city"));
        return !empCity.isEmpty() && !targetCity.isEmpty() && empCity.equalsIgnoreCase(targetCity);
    }

    private List<Map<String, Object>> fetchAllEmployees() {
        List<Map<String, Object>> collected = new ArrayList<>();
        final int pageSize = 200;
        for (int page = 0; page < 20; page++) {
            try {
                Object response = restClient.get()
                        .uri("/api/v1/employees/get-all?page={page}&size={size}", page, pageSize)
                        .accept(MediaType.APPLICATION_JSON)
                        .retrieve()
                        .body(Object.class);
                List<Map<String, Object>> batch = extractEmployeeList(response);
                if (batch.isEmpty()) {
                    break;
                }
                collected.addAll(batch);
                int totalPages = extractTotalPages(response);
                if ((totalPages > 0 && page + 1 >= totalPages) || (totalPages <= 0 && batch.size() < pageSize)) {
                    break;
                }
            } catch (Exception ex) {
                break;
            }
        }
        return collected;
    }

    private List<Map<String, Object>> extractEmployeeList(Object response) {
        if (response instanceof List<?> list) {
            return castMapList(list);
        }
        Map<String, Object> map = asMap(response);
        Object content = map.get("content");
        if (content instanceof List<?> list) {
            return castMapList(list);
        }
        Object data = map.get("data");
        return data instanceof List<?> list ? castMapList(list) : List.of();
    }

    private int extractTotalPages(Object response) {
        Map<String, Object> map = asMap(response);
        Map<String, Object> pageMeta = asMap(map.get("page"));
        Object raw = pageMeta.get("totalPages") != null ? pageMeta.get("totalPages") : map.get("totalPages");
        return raw instanceof Number num ? num.intValue() : -1;
    }

    private List<Map<String, Object>> castMapList(List<?> items) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object item : items) {
            Map<String, Object> row = asMap(item);
            if (!row.isEmpty()) {
                rows.add(row);
            }
        }
        return rows;
    }

    private Map<String, Object> asMap(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return Map.of();
        }
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() != null) {
                copy.put(entry.getKey().toString(), entry.getValue());
            }
        }
        return copy;
    }

    private String firstNonBlank(String primary, String fallback) {
        if (!primary.trim().isEmpty()) {
            return primary.trim();
        }
        return fallback.trim();
    }

    private String value(Map<String, Object> map, String key) {
        if (map == null || map.isEmpty()) {
            return "";
        }
        Object value = map.get(key);
        return value == null ? "" : value.toString();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
