package com.classicbusinessmodel.classicbusinessmodel.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerDto {

    private Integer customerNumber;

    private Integer id;

    private String customerName;

    private String contactFirstName;

    private String contactLastName;

    private String phone;

    private String addressLine1;

    private String addressLine2;

    private String city;

    private String state;

    private String postalCode;

    private String country;

    private Integer salesRepEmployeeNumber;

    private BigDecimal creditLimit;

    public Integer getEffectiveCustomerNumber() {
        return customerNumber != null ? customerNumber : id;
    }
}
