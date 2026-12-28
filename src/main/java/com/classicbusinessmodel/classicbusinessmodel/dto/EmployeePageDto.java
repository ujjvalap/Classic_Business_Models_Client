package com.classicbusinessmodel.classicbusinessmodel.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EmployeePageDto {

    private List<EmployeeDto> content;

    private List<EmployeeDto> data;

    private int size;

    private int number;

    private long totalElements;

    private int totalPages;

    private PageInfo page;

    public List<EmployeeDto> getRows() {
        if (content != null) {
            return content;
        }
        return data != null ? data : List.of();
    }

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
