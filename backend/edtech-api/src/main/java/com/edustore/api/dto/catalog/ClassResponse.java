package com.edustore.api.dto.catalog;

public class ClassResponse {

    private Long id;
    private String name;
    private Integer classNumber;
    private Long boardId;

    public ClassResponse() {
    }

    public ClassResponse(Long id, String name, Integer classNumber, Long boardId) {
        this.id = id;
        this.name = name;
        this.classNumber = classNumber;
        this.boardId = boardId;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Integer getClassNumber() {
        return classNumber;
    }

    public Long getBoardId() {
        return boardId;
    }
}