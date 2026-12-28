package com.classicbusinessmodel.classicbusinessmodel.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderItemRequest {

    private String productCode;

    private Integer quantityOrdered;

    private BigDecimal priceEach;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private IdRef id;

    public String resolveProductCode() {
        if (productCode != null && !productCode.isBlank()) {
            return productCode.trim();
        }
        return id != null && id.getProductCode() != null ? id.getProductCode().trim() : "";
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class IdRef {

        private String productCode;
    }
}
