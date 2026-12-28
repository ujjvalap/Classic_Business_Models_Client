package com.classicbusinessmodel.classicbusinessmodel.service;

import com.classicbusinessmodel.classicbusinessmodel.api.BackendApiClient;
import com.classicbusinessmodel.classicbusinessmodel.dto.EmployeeDto;
import com.classicbusinessmodel.classicbusinessmodel.dto.OfficeDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Clean Java API client for the Offices module (/api/offices).
 */
@Service
public class OfficeApiService {

    private final BackendApiClient api;
    private final RestClient restClient;

    @Autowired
    public OfficeApiService(BackendApiClient apiClient) {
        this.api = apiClient;
        this.restClient = apiClient.restClient();
    }

    // 1. Get all offices
    public List<OfficeDto> getAllOffices() {
        try {
            OfficeDto[] offices = restClient.get()
                    .uri("/api/offices")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(OfficeDto[].class);
            return offices == null ? List.of() : Arrays.asList(offices);
        } catch (Exception ex) {
            return List.of();
        }
    }

    // 2. Get office by office code (with list fallback)
    public OfficeDto getOfficeByCode(String officeCode) {
        if (officeCode == null || officeCode.isBlank()) {
            return null;
        }
        try {
            OfficeDto found = restClient.get()
                    .uri("/api/offices/{officeCode}", officeCode.trim())
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(OfficeDto.class);
            if (found != null) {
                return found;
            }
        } catch (Exception ignored) {
            // Fall back to matching from the complete list
        }
        return findOfficeByCodeOrCity(getAllOffices(), officeCode, "");
    }

    // 3. Create new office
    public void createOffice(OfficeDto office) {
        Map<String, Object> payload = buildOfficePayload(office.getOfficeCode(), office);
        restClient.post()
                .uri("/api/offices")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    // 4. Update office details (primary key officeCode stays locked to path code and cannot change)
    public void updateOffice(String officeCode, OfficeDto office) {
        String lockedCode = officeCode == null ? "" : officeCode.trim();
        Map<String, Object> payload = buildOfficePayload(lockedCode, office);
        restClient.put()
                .uri("/api/offices/{officeCode}", lockedCode)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    // 5. Find matching office by code or city
    public OfficeDto findOfficeByCodeOrCity(List<OfficeDto> offices, String officeCode, String city) {
        String code = clean(officeCode);
        String targetCity = clean(city);
        for (OfficeDto office : offices) {
            if (!code.isEmpty() && code.equalsIgnoreCase(clean(office.getOfficeCode()))) {
                return office;
            }
            if (!targetCity.isEmpty() && targetCity.equalsIgnoreCase(clean(office.getCity()))) {
                return office;
            }
        }
        return null;
    }

    // 6. Filter employees working in the selected office
    public List<EmployeeDto> filterEmployeesByOffice(OfficeDto office, List<EmployeeDto> allEmployees) {
        if (office == null) {
            return List.of();
        }
        if ((allEmployees == null || allEmployees.isEmpty())
                && office.getEmployees() != null
                && !office.getEmployees().isEmpty()) {
            return office.getEmployees();
        }
        String targetCode = clean(office.getOfficeCode());
        String targetCity = clean(office.getCity());
        List<EmployeeDto> matched = new ArrayList<>();
        if (allEmployees == null) {
            return matched;
        }
        for (EmployeeDto emp : allEmployees) {
            if (belongsToOffice(emp, targetCode, targetCity)) {
                matched.add(emp);
            }
        }
        return matched;
    }

    public String extractError(Exception ex, String fallback) {
        return api.extractErrorMessage(ex, fallback);
    }

    public String getBackendUrl() {
        return api.getBackendUrl();
    }

    private Map<String, Object> buildOfficePayload(String officeCode, OfficeDto office) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("officeCode", clean(officeCode));
        payload.put("city", clean(office.getCity()));
        payload.put("phone", clean(office.getPhone()));
        payload.put("addressLine1", clean(office.getAddressLine1()));
        payload.put("addressLine2", blankToNull(office.getAddressLine2()));
        payload.put("state", blankToNull(office.getState()));
        payload.put("country", clean(office.getCountry()));
        payload.put("postalCode", clean(office.getPostalCode()));
        payload.put("territory", clean(office.getTerritory()));
        return payload;
    }

    private boolean belongsToOffice(EmployeeDto emp, String targetCode, String targetCity) {
        String empCode = emp.getResolvedOfficeCode();
        if (!empCode.isEmpty() && !targetCode.isEmpty()) {
            return empCode.equalsIgnoreCase(targetCode);
        }
        String empCity = emp.getResolvedOfficeCity();
        return !empCity.isEmpty() && !targetCity.isEmpty() && empCity.equalsIgnoreCase(targetCity);
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
