package com.edustore.api.entity;

import jakarta.persistence.*;
import lombok.Getter;

@Getter
@Entity
@Table(name = "product_chapters")
public class ProductChapter {

    @EmbeddedId
    private ProductChapterId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("productId")
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("chapterId")
    @JoinColumn(name = "chapter_id")
    private Chapter chapter;

    public ProductChapter() {
    }

    public ProductChapter(Product product, Chapter chapter) {
        this.product = product;
        this.chapter = chapter;
        this.id = new ProductChapterId(
                product.getId(),
                chapter.getId()
        );
    }

}