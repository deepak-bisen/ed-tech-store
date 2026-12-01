package com.edustore.api.entity;

import jakarta.persistence.Embeddable;
import lombok.Getter;

import java.io.Serializable;
import java.util.Objects;

@Getter
@Embeddable
public class ProductClassId implements Serializable {

    private Long productId;
    private Long classId;

    public ProductClassId() {
    }

    public ProductClassId(Long productId, Long classId) {
        this.productId = productId;
        this.classId = classId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProductClassId that)) return false;
        return Objects.equals(productId, that.productId)
                && Objects.equals(classId, that.classId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, classId);
    }
}