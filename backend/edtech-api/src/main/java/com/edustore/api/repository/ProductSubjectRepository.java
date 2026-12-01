package com.edustore.api.repository;

import com.edustore.api.entity.ProductSubject;
import com.edustore.api.entity.ProductSubjectId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductSubjectRepository extends JpaRepository<ProductSubject, ProductSubjectId> {
    List<ProductSubject> findByIdProductId(Long productId);

    boolean existsBySubjectId(Long subjectId);
}
