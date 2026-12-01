package com.edustore.api.dto.product;

import com.edustore.api.entity.enums.ProductType;

public class CreateProductRequest {

    private String title;
    private String description;
    private ProductType productType;
    private Long pricePaise;
    private Integer accessDays;

    public CreateProductRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ProductType getProductType() {
        return productType;
    }

    public void setProductType(ProductType productType) {
        this.productType = productType;
    }

    public Long getPricePaise() {
        return pricePaise;
    }

    public void setPricePaise(Long pricePaise) {
        this.pricePaise = pricePaise;
    }

    public Integer getAccessDays() {
        return accessDays;
    }

    public void setAccessDays(Integer accessDays) {
        this.accessDays = accessDays;
    }
}