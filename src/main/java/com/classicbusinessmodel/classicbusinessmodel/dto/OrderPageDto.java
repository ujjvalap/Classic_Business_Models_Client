package com.classicbusinessmodel.classicbusinessmodel.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderPageDto {

    private List<OrderDto> content;

    // Direct pagination response
    private int size;

    private int number;

    private long totalElements;

    private int totalPages;

    // Nested pagination response
    private PageInfo page;

    public PageInfo getPage() {

        if (page != null) {

            return page;
        }

        PageInfo pageInfo = new PageInfo();

        pageInfo.setSize(size);
        pageInfo.setNumber(number);
        pageInfo.setTotalElements(totalElements);
        pageInfo.setTotalPages(totalPages);

        return pageInfo;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PageInfo {

        private int size;

        private int number;

        private long totalElements;

        private int totalPages;
    }
}