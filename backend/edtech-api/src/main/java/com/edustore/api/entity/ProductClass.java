package com.edustore.api.entity;

import jakarta.persistence.*;
import lombok.Getter;

@Getter
@Entity
@Table(name = "product_classes")
public class ProductClass {

    @EmbeddedId
    private ProductClassId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("productId")
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("classId")
    @JoinColumn(name = "class_id")
    private SchoolClass schoolClass;

    public ProductClass() {
    }

    public ProductClass(Product product, SchoolClass schoolClass) {
        this.product = product;
        this.schoolClass = schoolClass;
        this.id = new ProductClassId(
                product.getId(),
                schoolClass.getId()
        );
    }

}