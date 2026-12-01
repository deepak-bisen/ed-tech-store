package com.edustore.api.entity;

import jakarta.persistence.Embeddable;
import lombok.Getter;

import java.io.Serializable;
import java.util.Objects;

@Getter
@Embeddable
public class ProductChapterId implements Serializable {

    private Long productId;
    private Long chapterId;

    public ProductChapterId() {
    }

    public ProductChapterId(Long productId, Long chapterId) {
        this.productId = productId;
        this.chapterId = chapterId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProductChapterId that)) return false;
        return Objects.equals(productId, that.productId)
                && Objects.equals(chapterId, that.chapterId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, chapterId);
    }
}