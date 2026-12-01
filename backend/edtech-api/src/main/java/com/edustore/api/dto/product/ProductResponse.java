package com.edustore.api.dto.product;

import com.edustore.api.entity.enums.ProductType;

import java.util.ArrayList;
import java.util.List;

public class ProductResponse {

    private Long id;
    private String title;
    private String description;
    private ProductType productType;
    private Long pricePaise;
    private Integer accessDays;
    private List<ProductChapterResponse> chapters;

    public ProductResponse() {
        this.chapters = new ArrayList<>();
    }

    public ProductResponse(
            Long id,
            String title,
            String description,
            ProductType productType,
            Long pricePaise,
            Integer accessDays
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.productType = productType;
        this.pricePaise = pricePaise;
        this.accessDays = accessDays;
        this.chapters = new ArrayList<>();
    }

    public ProductResponse(
            Long id,
            String title,
            String description,
            ProductType productType,
            Long pricePaise,
            Integer accessDays,
            List<ProductChapterResponse> chapters
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.productType = productType;
        this.pricePaise = pricePaise;
        this.accessDays = accessDays;
        this.chapters = chapters != null ? chapters : new ArrayList<>();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ProductType getProductType() {
        return productType;
    }

    public Long getPricePaise() {
        return pricePaise;
    }

    public Integer getAccessDays() {
        return accessDays;
    }

    public List<ProductChapterResponse> getChapters() {
        return chapters;
    }
}