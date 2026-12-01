package com.edustore.api.entity;

import jakarta.persistence.*;
import lombok.Getter;

@Getter
@Entity
@Table(name = "product_subjects")
public class ProductSubject {

    @EmbeddedId
    private ProductSubjectId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("productId")
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("subjectId")
    @JoinColumn(name = "subject_id")
    private Subject subject;

    public ProductSubject() {
    }

    public ProductSubject(Product product, Subject subject) {
        this.product = product;
        this.subject = subject;
        this.id = new ProductSubjectId(
                product.getId(),
                subject.getId()
        );
    }

}