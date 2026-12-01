package com.edustore.api.dto.catalog;

public class BoardResponse {

    private Long id;
    private String name;
    private String code;
    private String description;

    public BoardResponse() {
    }

    public BoardResponse(Long id, String name, String code, String description) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}