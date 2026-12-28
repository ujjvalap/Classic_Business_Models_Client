package com.classicbusinessmodel.classicbusinessmodel.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EmployeeFormDto {

    private Integer employeeNumber;

    private String firstName;

    private String lastName;

    private String jobTitle;

    private String officeInput;

    private String email;

    private String managerInput;

    private String extension;
}
