package com.classicbusinessmodel.classicbusinessmodel.home;

public class Member {

    private String name;
    private String role;
    private String description;
    private String icon;
    private String photo;
    private String link;
    private boolean featured;

    public Member(String name, String role, String description, String icon, String photo, String link, boolean featured) {
        this.name = name;
        this.role = role;
        this.description = description;
        this.icon = icon;
        this.photo = photo;
        this.link = link;
        this.featured = featured;
    }

    public String getName() {

        return name;
    }

    public String getRole() {
        return role;
    }

    public String getDescription() {

        return description;
    }

    public String getIcon() {
        return icon;
    }

    public String getPhoto() {

        return photo;
    }

    public String getLink() {
        return link;
    }

    public boolean isFeatured() {

        return featured;
    }
}
