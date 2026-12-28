package com.classicbusinessmodel.classicbusinessmodel.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EmployeeDto {

    private Integer employeeNumber;

    private Integer managerNumber;

    private Integer reportsTo;

    private Integer id;

    private String firstName;

    private String lastName;

    private String extension;

    private String email;

    private String officeCode;

    private String officeCity;

    private String managerName;

    private String fullName;

    private String name;

    private String jobTitle;

    private OfficeDto office;

    public Integer getEffectiveEmployeeNumber() {
        if (employeeNumber != null) {
            return employeeNumber;
        }
        return managerNumber != null ? managerNumber : id;
    }

    public Integer getEffectiveManagerNumber() {
        return managerNumber != null ? managerNumber : reportsTo;
    }

    public String getDisplayName() {
        String combined = ((firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "")).trim();
        if (!combined.isEmpty()) {
            return combined;
        }
        if (managerName != null && !managerName.isBlank()) {
            return managerName.trim();
        }
        if (fullName != null && !fullName.isBlank()) {
            return fullName.trim();
        }
        return name != null && !name.isBlank() ? name.trim() : "";
    }

    public String getResolvedOfficeCode() {
        if (office != null && office.getOfficeCode() != null && !office.getOfficeCode().isBlank()) {
            return office.getOfficeCode().trim();
        }
        return officeCode != null ? officeCode.trim() : "";
    }

    public String getResolvedOfficeCity() {
        if (office != null && office.getCity() != null && !office.getCity().isBlank()) {
            return office.getCity().trim();
        }
        return officeCity != null ? officeCity.trim() : "";
    }
}
