package com.edustore.api.dto.product;

public class ProductChapterResponse {

    private Long id;
    private String title;
    private Integer chapterNumber;
    private String description;
    private boolean free;
    private Long subjectId;

    public ProductChapterResponse() {
    }

    public ProductChapterResponse(
            Long id,
            String title,
            Integer chapterNumber,
            String description,
            boolean free,
            Long subjectId
    ) {
        this.id = id;
        this.title = title;
        this.chapterNumber = chapterNumber;
        this.description = description;
        this.free = free;
        this.subjectId = subjectId;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public Integer getChapterNumber() {
        return chapterNumber;
    }

    public String getDescription() {
        return description;
    }

    public boolean isFree() {
        return free;
    }

    public Long getSubjectId() {
        return subjectId;
    }
}