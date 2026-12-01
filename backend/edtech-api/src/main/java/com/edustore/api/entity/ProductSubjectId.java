package com.edustore.api.entity;

import jakarta.persistence.Embeddable;
import lombok.Getter;

import java.io.Serializable;
import java.util.Objects;

@Getter
@Embeddable
public class ProductSubjectId implements Serializable {

    private Long productId;
    private Long subjectId;

    public ProductSubjectId() {
    }

    public ProductSubjectId(Long productId, Long subjectId) {
        this.productId = productId;
        this.subjectId = subjectId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProductSubjectId that)) return false;
        return Objects.equals(productId, that.productId)
                && Objects.equals(subjectId, that.subjectId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, subjectId);
    }
}