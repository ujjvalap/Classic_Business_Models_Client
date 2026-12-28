package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeeDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OfficeDto;
import com.classicbusinessmodel.classicbusinessmodel.service.EmployeeApiService;
import com.classicbusinessmodel.classicbusinessmodel.service.OfficeApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Spring MVC controller for Office Management using typed OfficeDto and OfficeApiService.
 */
@Controller
@RequestMapping("/offices")
public class OfficePageController {

    private final OfficeApiService officeApi;
    private final EmployeeApiService employeeApi;

    @Autowired
    public OfficePageController(OfficeApiService officeApi, EmployeeApiService employeeApi) {
        this.officeApi = officeApi;
        this.employeeApi = employeeApi;
    }

    @GetMapping
    public String showOfficePage(
            @RequestParam(name = "search", required = false, defaultValue = "") String search,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "editCode", required = false) String editCode,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            Model model) {

        List<OfficeDto> offices = officeApi.getAllOffices();
        List<OfficeDto> filtered = new ArrayList<>();
        String keyword = search.trim().toLowerCase();
        for (OfficeDto office : offices) {
            String searchable = String.join(" ",
                    safe(office.getCity()),
                    safe(office.getPhone()),
                    safe(office.getCountry()),
                    safe(office.getTerritory()));
            if (keyword.isEmpty() || searchable.toLowerCase().contains(keyword)) {
                filtered.add(office);
            }
        }
        if (size != 5 && size != 10 && size != 20 && size != 50) {
            size = 10;
        }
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

        if ("view".equalsIgnoreCase(modal) && editCode != null) {
            OfficeDto office = resolveOffice(offices, editCode);
            if (office != null) {
                List<EmployeeDto> officeEmployees =
                        officeApi.filterEmployeesByOffice(office, employeeApi.getAllEmployees());
                model.addAttribute("modalMode", "view");
                model.addAttribute("office", office);
                model.addAttribute("officeEmployees", officeEmployees);
                model.addAttribute("employeeCount", officeEmployees.size());
            }
        } else if ("add".equalsIgnoreCase(modal)) {
            model.addAttribute("modalMode", "add");
            model.addAttribute("isEdit", false);
            model.addAttribute("office", new OfficeDto());
        } else if ("edit".equalsIgnoreCase(modal) && editCode != null) {
            OfficeDto office = resolveOffice(offices, editCode);
            if (office != null) {
                model.addAttribute("modalMode", "edit");
                model.addAttribute("isEdit", true);
                model.addAttribute("office", office);
            }
        }
        return "office/office-list";
    }

    @PostMapping("/save")
    public String saveOffice(
            @ModelAttribute("office") OfficeDto office,
            @RequestParam(name = "isEdit", defaultValue = "false") boolean isEdit,
            RedirectAttributes redirectAttributes) {
        try {
            if (isEdit) {
                officeApi.updateOffice(office.getOfficeCode(), office);
            } else {
                officeApi.createOffice(office);
            }
            redirectAttributes.addFlashAttribute("toastType", "success");
            redirectAttributes.addFlashAttribute("statusMessage",
                    isEdit ? "Office updated successfully!" : "Office added successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("toastType", "error");
            redirectAttributes.addFlashAttribute("statusMessage",
                    officeApi.extractError(ex, "Could not save office. Check required fields or backend connection at "
                            + officeApi.getBackendUrl() + "."));
        }
        return "redirect:/offices";
    }

    private OfficeDto resolveOffice(List<OfficeDto> offices, String editCode) {
        OfficeDto office = officeApi.getOfficeByCode(editCode);
        return office != null ? office : officeApi.findOfficeByCodeOrCity(offices, editCode, "");
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
