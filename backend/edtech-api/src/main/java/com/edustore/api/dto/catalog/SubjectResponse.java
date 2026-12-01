package com.edustore.api.dto.catalog;

public class SubjectResponse {

    private Long id;
    private String name;
    private String code;
    private String description;
    private Long classId;

    public SubjectResponse() {
    }

    public SubjectResponse(
            Long id,
            String name,
            String code,
            String description,
            Long classId
    ) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.description = description;
        this.classId = classId;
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

    public Long getClassId() {
        return classId;
    }
}