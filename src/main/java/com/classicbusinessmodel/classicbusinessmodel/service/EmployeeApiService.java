package com.classicbusinessmodel.classicbusinessmodel.service;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeeDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeePageDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OfficeDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Clean Java API client for the Employees module (/api/v1/employees).
 */
@Service
public class EmployeeApiService {

    private final BackendApiClient api;
    private final RestClient restClient;
    private final OfficeApiService officeApi;

    @Autowired
    public EmployeeApiService(BackendApiClient apiClient, OfficeApiService officeApi) {
        this.api = apiClient;
        this.restClient = apiClient.restClient();
        this.officeApi = officeApi;
    }

    // 1. Get paginated and keyword-searched employees
    public EmployeePageDto getEmployeesPage(int page, int size, String keyword) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 50));
        String cleanKeyword = keyword == null ? "" : keyword.trim();

        EmployeePageDto result = restClient.get()
                .uri(builder -> {
                    builder.path("/api/v1/employees/get-all")
                            .queryParam("page", safePage)
                            .queryParam("size", safeSize);
                    if (!cleanKeyword.isEmpty()) {
                        builder.queryParam("keyword", cleanKeyword);
                    }
                    return builder.build();
                })
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(EmployeePageDto.class);
        return result == null ? new EmployeePageDto() : result;
    }

    // 2. Get all employees across pages (for suggestions and Office employee list)
    public List<EmployeeDto> getAllEmployees() {
        List<EmployeeDto> collected = new ArrayList<>();
        final int pageSize = 200;
        for (int page = 0; page < 20; page++) {
            try {
                EmployeePageDto batchPage = getEmployeesPage(page, pageSize, "");
                List<EmployeeDto> batch = batchPage.getRows();
                if (batch.isEmpty()) {
                    break;
                }
                collected.addAll(batch);
                int totalPages = batchPage.getPage().getTotalPages();
                if ((totalPages > 0 && page + 1 >= totalPages) || (totalPages <= 0 && batch.size() < pageSize)) {
                    break;
                }
            } catch (Exception ex) {
                break;
            }
        }
        return collected;
    }

    // 3. Get single employee by primary key
    public EmployeeDto getEmployeeById(Integer employeeNumber) {
        if (employeeNumber == null) {
            return null;
        }
        try {
            return api.getOne("/api/v1/employees/{id}", EmployeeDto.class, employeeNumber);
        } catch (Exception ex) {
            return null;
        }
    }

    // 4. Get managers list for "Reports To" selection
    public List<EmployeeDto> getManagers() {
        List<EmployeeDto> managers = List.of();
        try {
            managers = api.getList("/api/v1/employees/managers", EmployeeDto.class);
        } catch (Exception ignored) {
            // Fallback below
        }
        if (managers.isEmpty()) {
            managers = getAllEmployees();
        }
        List<EmployeeDto> valid = new ArrayList<>();
        for (EmployeeDto emp : managers) {
            if (emp.getEffectiveEmployeeNumber() != null) {
                valid.add(emp);
            }
        }
        return valid;
    }

    // 5. Get distinct existing job titles for datalist suggestions
    public List<String> getExistingJobTitles() {
        Set<String> titles = new LinkedHashSet<>();
        for (EmployeeDto emp : getAllEmployees()) {
            if (emp.getJobTitle() != null && !emp.getJobTitle().isBlank()) {
                titles.add(emp.getJobTitle().trim());
            }
        }
        return new ArrayList<>(titles);
    }

    // 6. Add a new employee
    public void addEmployee(Map<String, Object> payload) {
        restClient.post()
                .uri("/api/v1/employees/add")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    // 7. Update an existing employee
    public void updateEmployee(Integer employeeNumber, Map<String, Object> payload) {
        restClient.put()
                .uri("/api/v1/employees/{id}", employeeNumber)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    // 8. Resolve complete assigned office details for an employee
    public OfficeDto resolveOfficeForEmployee(Integer employeeNumber) {
        EmployeeDto emp = getEmployeeById(employeeNumber);
        EmployeeDto fallbackRow = findEmployeeInList(employeeNumber);

        String officeCode = firstNonBlank(
                emp != null ? emp.getResolvedOfficeCode() : "",
                fallbackRow != null ? fallbackRow.getResolvedOfficeCode() : "");
        String officeCity = firstNonBlank(
                emp != null ? emp.getResolvedOfficeCity() : "",
                fallbackRow != null ? fallbackRow.getResolvedOfficeCity() : "");

        if (officeCode.isEmpty() && officeCity.isEmpty()) {
            return emp != null ? emp.getOffice() : null;
        }

        List<OfficeDto> offices = officeApi.getAllOffices();
        OfficeDto matched = officeApi.findOfficeByCodeOrCity(offices, officeCode, officeCity);
        if (matched == null && !officeCode.isEmpty()) {
            matched = officeApi.getOfficeByCode(officeCode);
        }

        OfficeDto nested = emp != null ? emp.getOffice() : null;
        if (matched == null) {
            matched = nested;
        }
        if (matched != null && (matched.getCity() == null || matched.getCity().isBlank()) && !officeCity.isEmpty()) {
            matched.setCity(officeCity);
        }
        return matched;
    }

    public Map<String, Object> buildEmployeePayload(
            Integer employeeNumber,
            String firstName,
            String lastName,
            String jobTitle,
            String email,
            String extension,
            String officeCode,
            Integer managerNumber,
            boolean isUpdate) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("firstName", firstName);
        payload.put("lastName", lastName);
        payload.put("jobTitle", jobTitle);
        payload.put("email", email);
        payload.put("extension", extension);
        payload.put("officeCode", officeCode);
        payload.put("managerNumber", managerNumber);
        if (isUpdate && employeeNumber != null) {
            payload.put("employeeNumber", employeeNumber);
        }
        return payload;
    }

    public String extractError(Exception ex, String fallback) {
        return api.extractErrorMessage(ex, fallback);
    }

    public String getBackendUrl() {
        return api.getBackendUrl();
    }

    private EmployeeDto findEmployeeInList(Integer employeeNumber) {
        if (employeeNumber == null) {
            return null;
        }
        for (EmployeeDto row : getAllEmployees()) {
            if (employeeNumber.equals(row.getEffectiveEmployeeNumber())) {
                return row;
            }
        }
        return null;
    }

    private String firstNonBlank(String primary, String fallback) {
        return primary != null && !primary.isBlank() ? primary.trim() : (fallback != null ? fallback.trim() : "");
    }
}
