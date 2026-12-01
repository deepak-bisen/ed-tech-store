package com.edustore.api.repository;

import com.edustore.api.entity.ProductClass;
import com.edustore.api.entity.ProductClassId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductClassRepository extends JpaRepository<ProductClass, ProductClassId> {

    List<ProductClass> findByIdProductId(Long productId);

    boolean existsByIdProductIdAndIdClassId(Long productId, Long classId);

    boolean existsBySchoolClassId(Long classId);
}