package com.classicbusinessmodel.classicbusinessmodel.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class OrderDto {

    private Integer orderNumber;

    private Integer customerNumber;

    private LocalDate orderDate;

    private LocalDate requiredDate;

    private LocalDate shippedDate;

    private String status;

    private String comments;

    private BigDecimal totalAmount;
}