package com.classicbusinessmodel.classicbusinessmodel.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerDetailsDto {

    private CustomerDto customer;

    private CustomerDto customerDetails;

    private CustomerDto customerInfo;

    private EmployeeDto salesRepresentative;

    private EmployeeDto salesRep;

    private EmployeeDto employee;

    private List<CustomerOrderDto> orders;

    private List<CustomerOrderDto> orderHistory;

    private List<CustomerPaymentDto> payments;

    private List<CustomerPaymentDto> paymentHistory;

    private String formattedCreditLimit;

    public CustomerDto getResolvedCustomer() {
        if (customer != null) {
            return customer;
        }
        return customerDetails != null ? customerDetails : customerInfo;
    }

    public EmployeeDto getResolvedSalesRep() {
        if (salesRepresentative != null) {
            return salesRepresentative;
        }
        return salesRep != null ? salesRep : employee;
    }

    public List<CustomerOrderDto> getResolvedOrders() {
        if (orders != null) {
            return orders;
        }
        return orderHistory != null ? orderHistory : List.of();
    }

    public List<CustomerPaymentDto> getResolvedPayments() {
        if (payments != null) {
            return payments;
        }
        return paymentHistory != null ? paymentHistory : List.of();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CustomerOrderDto {

        private Integer orderNumber;

        private String orderDate;

        private String requiredDate;

        private String shippedDate;

        private String status;

        private String comments;

        private List<CustomerProductDto> products;

        private List<CustomerProductDto> items;

        private List<CustomerProductDto> orderDetails;

        public List<CustomerProductDto> getResolvedProducts() {
            if (products != null) {
                return products;
            }
            if (items != null) {
                return items;
            }
            return orderDetails != null ? orderDetails : List.of();
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CustomerProductDto {

        private String productCode;

        private String productName;

        private Integer quantityOrdered;

        private BigDecimal priceEach;

        private Integer orderLineNumber;

        private IdRef id;

        private ProductRef product;

        private String formattedPrice;

        public String getResolvedProductCode() {
            if (productCode != null && !productCode.isBlank()) {
                return productCode;
            }
            return id != null ? id.getProductCode() : null;
        }

        public String getResolvedProductName() {
            if (productName != null && !productName.isBlank()) {
                return productName;
            }
            return product != null ? product.getProductName() : null;
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CustomerPaymentDto {

        private String checkNumber;

        private String paymentDate;

        private BigDecimal amount;

        private IdRef id;

        private String formattedAmount;

        public String getResolvedCheckNumber() {
            if (checkNumber != null && !checkNumber.isBlank()) {
                return checkNumber;
            }
            return id != null ? id.getCheckNumber() : null;
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class IdRef {

        private String productCode;

        private String checkNumber;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProductRef {

        private String productName;
    }
}
