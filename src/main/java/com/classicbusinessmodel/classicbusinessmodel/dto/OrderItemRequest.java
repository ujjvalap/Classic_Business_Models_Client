package com.classicbusinessmodel.classicbusinessmodel.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class OrderItemRequest {

    private String productCode;

    private Integer quantityOrdered;

    private BigDecimal priceEach;
}