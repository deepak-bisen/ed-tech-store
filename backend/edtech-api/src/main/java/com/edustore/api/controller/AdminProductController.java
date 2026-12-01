package com.edustore.api.controller;

import com.edustore.api.dto.product.*;
import com.edustore.api.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/products")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(
            @RequestBody CreateProductRequest request
    ) {
        return productService.createProduct(request);
    }

    @PostMapping("/{productId}/chapters")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void mapProductToChapter(
            @PathVariable Long productId,
            @RequestBody MapChapterProductRequest request
    ) {
        productService.mapProductToChapter(
                productId,
                request.getChapterId()
        );
    }

    @PostMapping("/{productId}/subjects")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void mapProductToSubject(
            @PathVariable Long productId,
            @RequestBody MapSubjectProductRequest request
    ) {
        productService.mapProductToSubject(
                productId,
                request.getSubjectId()
        );
    }

    @PostMapping("/{productId}/classes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void mapProductToClass(
            @PathVariable Long productId,
            @RequestBody MapClassProductRequest request
    ) {
        productService.mapProductToClass(
                productId,
                request.getClassId()
        );
    }
}