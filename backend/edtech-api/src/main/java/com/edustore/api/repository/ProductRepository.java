package com.edustore.api.repository;

import com.edustore.api.entity.Product;
import com.edustore.api.entity.enums.ProductType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findAllByTitleIgnoreCase(String title);

    List<Product> findByActiveTrue();

    List<Product> findByProductTypeAndActiveTrue(ProductType productType);

    List<Product> findByProductType(ProductType productType);

    boolean existsByTitleAndProductType(
            String title,
            ProductType productType
    );
}
