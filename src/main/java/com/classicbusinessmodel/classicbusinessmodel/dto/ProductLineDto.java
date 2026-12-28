package com.classicbusinessmodel.classicbusinessmodel.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductLineDto {

    private String productLine;

    private String textDescription;

    private String htmlDescription;

    public ProductLineDto(String productLine) {
        this.productLine = productLine;
    }
}
