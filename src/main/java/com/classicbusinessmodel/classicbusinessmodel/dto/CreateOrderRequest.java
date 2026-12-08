package com.classicbusinessmodel.classicbusinessmodel.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CreateOrderRequest {

    private Integer orderNumber;

    private Integer customerNumber;

    private LocalDate orderDate;

    private LocalDate requiredDate;

    private LocalDate shippedDate;

    private String status;

    private String comments;

    private List<OrderItemRequest> items;
}