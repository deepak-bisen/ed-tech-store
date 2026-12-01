package com.edustore.api.repository;

import com.edustore.api.entity.ProductChapter;
import com.edustore.api.entity.ProductChapterId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductChapterRepository
        extends JpaRepository<ProductChapter, ProductChapterId> {

    List<ProductChapter> findByIdProductId(Long productId);

    boolean existsByChapterId(Long chapterId);
}