package com.classicbusinessmodel.classicbusinessmodel.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CreateOrderRequest {

    private Integer orderNumber;

    private Integer customerNumber;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate orderDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate requiredDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate shippedDate;

    private String status;

    private String comments;

    private List<OrderItemRequest> items = new ArrayList<>();
}
