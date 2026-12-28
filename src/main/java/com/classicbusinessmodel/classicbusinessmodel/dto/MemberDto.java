package com.classicbusinessmodel.classicbusinessmodel.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MemberDto {

    private final String name;
    private final String role;
    private final String description;
    private final String icon;
    private final String photo;
    private final String link;
    private final boolean featured;
}
