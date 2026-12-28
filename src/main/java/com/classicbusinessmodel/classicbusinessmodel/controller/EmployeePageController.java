package com.classicbusinessmodel.classicbusinessmodel.controller;

import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeeDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeeFormDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeePageDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OfficeDto;
import com.classicbusinessmodel.classicbusinessmodel.service.EmployeeApiService;
import com.classicbusinessmodel.classicbusinessmodel.service.OfficeApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pure Spring MVC controller for Employee Management using typed EmployeeDto and EmployeeApiService.
 */
@Controller
public class EmployeePageController {

    private final EmployeeApiService employeeApi;
    private final OfficeApiService officeApi;

    @Autowired
    public EmployeePageController(EmployeeApiService employeeApi, OfficeApiService officeApi) {
        this.employeeApi = employeeApi;
        this.officeApi = officeApi;
    }

    @GetMapping("/employees")
    public String showEmployeeList(
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "5") int size,
            @RequestParam(name = "modal", required = false) String modal,
            @RequestParam(name = "editId", required = false) Integer editId,
            Model model) {

        loadEmployeeTable(search, page, size, model);

        if ("add".equalsIgnoreCase(modal)) {
            prepareModalSuggestions(null, null, model);
            model.addAttribute("modalMode", "add");
            model.addAttribute("isEdit", false);
            model.addAttribute("requireManager", true);
            model.addAttribute("empForm", new EmployeeFormDto());
        } else if ("edit".equalsIgnoreCase(modal) && editId != null) {
            prepareEditModal(editId, model);
        }
        return "employee/employee-list";
    }

    @PostMapping("/employees/save")
    public String saveEmployee(
            @ModelAttribute("empForm") EmployeeFormDto empForm,
            @RequestParam(name = "isEdit", defaultValue = "false") boolean isEdit,
            @RequestParam(name = "filterSearch", defaultValue = "") String filterSearch,
            @RequestParam(name = "filterPage", defaultValue = "0") int filterPage,
            @RequestParam(name = "filterSize", defaultValue = "5") int filterSize,
            Model model,
            RedirectAttributes redirectAttributes) {

        String officeInput = clean(empForm.getOfficeInput());
        String resolvedOfficeCode = resolveOfficeCode(officeInput);
        if (resolvedOfficeCode == null && !officeInput.isEmpty()) {
            return reopenModalWithError(empForm, isEdit, filterSearch, filterPage, filterSize,
                    "Office '" + officeInput + "' was not found. Pick an office from the list.", model);
        }

        Integer resolvedManagerNo = null;
        String cleanManager = clean(empForm.getManagerInput());
        if (!cleanManager.isEmpty()
                && !"no manager".equalsIgnoreCase(cleanManager)
                && !"none".equalsIgnoreCase(cleanManager)) {
            resolvedManagerNo = resolveManagerNumber(cleanManager);
            if (resolvedManagerNo == null) {
                return reopenModalWithError(empForm, isEdit, filterSearch, filterPage, filterSize,
                        "Manager '" + cleanManager + "' was not found. Pick a manager from Reports To.", model);
            }
            if (isEdit && resolvedManagerNo.equals(empForm.getEmployeeNumber())) {
                return reopenModalWithError(empForm, isEdit, filterSearch, filterPage, filterSize,
                        "An employee cannot report to themselves. Choose a different manager.", model);
            }
        }

        Map<String, Object> payload = employeeApi.buildEmployeePayload(
                empForm.getEmployeeNumber(),
                clean(empForm.getFirstName()),
                clean(empForm.getLastName()),
                clean(empForm.getJobTitle()),
                clean(empForm.getEmail()),
                clean(empForm.getExtension()),
                resolvedOfficeCode,
                resolvedManagerNo,
                isEdit);

        try {
            if (isEdit && empForm.getEmployeeNumber() != null) {
                employeeApi.updateEmployee(empForm.getEmployeeNumber(), payload);
                redirectAttributes.addFlashAttribute("toastType", "info");
                redirectAttributes.addFlashAttribute("toastMessage", "Employee updated successfully!");
            } else {
                employeeApi.addEmployee(payload);
                redirectAttributes.addFlashAttribute("toastType", "success");
                redirectAttributes.addFlashAttribute("toastMessage", "Employee added successfully!");
            }
            redirectAttributes.addAttribute("search", clean(filterSearch));
            redirectAttributes.addAttribute("page", isEdit ? filterPage : 0);
            redirectAttributes.addAttribute("size", filterSize);
            return "redirect:/employees";
        } catch (Exception ex) {
            String message = employeeApi.extractError(ex, "Unable to save employee. Check input fields.");
            return reopenModalWithError(empForm, isEdit, filterSearch, filterPage, filterSize, message, model);
        }
    }

    @GetMapping("/employees/view/{id}")
    public String viewEmployeeDetails(@PathVariable("id") Integer id, Model model) {
        OfficeDto office = employeeApi.resolveOfficeForEmployee(id);
        boolean found = office != null;
        model.addAttribute("employeeId", id);
        model.addAttribute("officeFound", found);
        model.addAttribute("office", found ? office : new OfficeDto());
        return "employee/employee-details";
    }

    private void loadEmployeeTable(String search, int page, int size, Model model) {
        int safeSize = Math.max(1, Math.min(size, 50));
        int safePage = Math.max(0, page);
        String cleanSearch = clean(search);

        List<EmployeeDto> employees = List.of();
        int currentPage = safePage;
        int totalPages = 1;
        String loadError = null;

        try {
            EmployeePageDto pageData = employeeApi.getEmployeesPage(safePage, safeSize, cleanSearch);
            employees = pageData.getRows();
            currentPage = Math.max(0, pageData.getPage().getNumber());
            totalPages = Math.max(1, pageData.getPage().getTotalPages());
        } catch (Exception ex) {
            loadError = "Unable to load employees. Check backend connection at " + employeeApi.getBackendUrl() + ".";
        }

        model.addAttribute("employees", employees);
        model.addAttribute("search", cleanSearch);
        model.addAttribute("page", currentPage);
        model.addAttribute("size", safeSize);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("loadError", loadError);
    }

    private void prepareEditModal(Integer editId, Model model) {
        EmployeeDto emp = employeeApi.getEmployeeById(editId);
        if (emp == null) {
            model.addAttribute("toastType", "info");
            model.addAttribute("toastMessage", "Employee was not found.");
            return;
        }

        String officeInput = emp.getResolvedOfficeCity();
        String officeCode = emp.getResolvedOfficeCode();
        if (officeInput.isEmpty() && !officeCode.isEmpty()) {
            OfficeDto matched = officeApi.findOfficeByCodeOrCity(officeApi.getAllOffices(), officeCode, "");
            officeInput = matched != null ? clean(matched.getCity()) : officeCode;
        }

        Integer mgrId = emp.getEffectiveManagerNumber();
        String managerName = clean(emp.getManagerName());
        if (managerName.isEmpty() && mgrId != null) {
            for (EmployeeDto m : employeeApi.getManagers()) {
                if (mgrId.equals(m.getEffectiveEmployeeNumber())) {
                    managerName = m.getDisplayName();
                    break;
                }
            }
        }

        EmployeeFormDto form = new EmployeeFormDto();
        form.setEmployeeNumber(editId);
        form.setFirstName(clean(emp.getFirstName()));
        form.setLastName(clean(emp.getLastName()));
        form.setJobTitle(clean(emp.getJobTitle()));
        form.setOfficeInput(officeInput);
        form.setEmail(clean(emp.getEmail()));
        form.setManagerInput(managerName);
        form.setExtension(clean(emp.getExtension()));

        prepareModalSuggestions(editId, clean(emp.getJobTitle()), model);
        model.addAttribute("modalMode", "edit");
        model.addAttribute("isEdit", true);
        model.addAttribute("requireManager", !managerName.isEmpty() || mgrId != null);
        model.addAttribute("empForm", form);
    }

    private String reopenModalWithError(
            EmployeeFormDto empForm,
            boolean isEdit,
            String search,
            int page,
            int size,
            String message,
            Model model) {
        loadEmployeeTable(search, page, size, model);
        prepareModalSuggestions(isEdit ? empForm.getEmployeeNumber() : null, clean(empForm.getJobTitle()), model);
        model.addAttribute("modalMode", isEdit ? "edit" : "add");
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("requireManager", !isEdit || !clean(empForm.getManagerInput()).isEmpty());
        model.addAttribute("empForm", empForm);
        model.addAttribute("toastType", "info");
        model.addAttribute("toastMessage", message);
        return "employee/employee-list";
    }

    private void prepareModalSuggestions(Integer excludeEmployeeId, String currentJobTitle, Model model) {
        List<String> jobs = new ArrayList<>(employeeApi.getExistingJobTitles());
        if (currentJobTitle != null && !currentJobTitle.isEmpty() && !jobs.contains(currentJobTitle)) {
            jobs.add(currentJobTitle);
        }

        List<String> officeCities = new ArrayList<>();
        for (OfficeDto office : officeApi.getAllOffices()) {
            String city = clean(office.getCity());
            if (!city.isEmpty()) {
                officeCities.add(city);
            }
        }

        List<String> managerNames = new ArrayList<>();
        for (EmployeeDto mgr : employeeApi.getManagers()) {
            Integer mgrNo = mgr.getEffectiveEmployeeNumber();
            String name = mgr.getDisplayName();
            if ((excludeEmployeeId == null || !excludeEmployeeId.equals(mgrNo)) && !name.isEmpty()) {
                managerNames.add(name);
            }
        }

        model.addAttribute("jobTitleOptions", jobs);
        model.addAttribute("officeOptions", officeCities);
        model.addAttribute("managerOptions", managerNames);
    }

    private String resolveOfficeCode(String rawOffice) {
        if (rawOffice.isEmpty()) {
            return null;
        }
        List<OfficeDto> offices = officeApi.getAllOffices();
        if (offices.isEmpty()) {
            return rawOffice;
        }
        OfficeDto match = officeApi.findOfficeByCodeOrCity(offices, rawOffice, rawOffice);
        return match != null ? clean(match.getOfficeCode()) : null;
    }

    private Integer resolveManagerNumber(String rawManager) {
        if (rawManager.matches("\\d+")) {
            return Integer.valueOf(rawManager);
        }
        for (EmployeeDto mgr : employeeApi.getManagers()) {
            if (rawManager.equalsIgnoreCase(mgr.getDisplayName())) {
                return mgr.getEffectiveEmployeeNumber();
            }
        }
        return null;
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
