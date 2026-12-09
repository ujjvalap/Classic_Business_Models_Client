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
            if (office != null) {
                model.addAttribute("modalMode", "view");
                model.addAttribute("isView", true);
                model.addAttribute("office", office);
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

    private String value(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? "" : value.toString();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
