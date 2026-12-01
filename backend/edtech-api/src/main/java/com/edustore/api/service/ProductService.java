package com.edustore.api.service;

import com.edustore.api.dto.product.CreateProductRequest;
import com.edustore.api.dto.product.ProductChapterResponse;
import com.edustore.api.dto.product.ProductResponse;
import com.edustore.api.entity.Chapter;
import com.edustore.api.entity.Product;
import com.edustore.api.entity.ProductChapter;
import com.edustore.api.entity.ProductChapterId;
import com.edustore.api.entity.ProductSubject;
import com.edustore.api.entity.ProductSubjectId;
import com.edustore.api.entity.Subject;
import com.edustore.api.entity.ProductClass;
import com.edustore.api.entity.ProductClassId;
import com.edustore.api.entity.SchoolClass;
import com.edustore.api.entity.enums.ProductType;
import com.edustore.api.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ChapterRepository chapterRepository;
    private final ProductChapterRepository productChapterRepository;
    private final ProductSubjectRepository productSubjectRepository;
    private final SubjectRepository subjectRepository;
    private final ProductClassRepository productClassRepository;
    private final SchoolClassRepository schoolClassRepository;

    public ProductService(
            ProductRepository productRepository,
            ChapterRepository chapterRepository,
            ProductChapterRepository productChapterRepository,
            ProductSubjectRepository productSubjectRepository,
            SubjectRepository subjectRepository,
            ProductClassRepository productClassRepository,
            SchoolClassRepository schoolClassRepository
    ) {
        this.productRepository = productRepository;
        this.chapterRepository = chapterRepository;
        this.productChapterRepository = productChapterRepository;
        this.productSubjectRepository = productSubjectRepository;
        this.subjectRepository = subjectRepository;
        this.productClassRepository = productClassRepository;
        this.schoolClassRepository = schoolClassRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {
        return productRepository.findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {

        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Product title is required");
        }

        if (request.getProductType() == null) {
            throw new IllegalArgumentException("Product type is required");
        }

        if (request.getPricePaise() == null || request.getPricePaise() < 0) {
            throw new IllegalArgumentException("Price must be zero or greater");
        }

        if (request.getAccessDays() != null && request.getAccessDays() < 0) {
            throw new IllegalArgumentException("Access days cannot be negative");
        }

        Product product = new Product();
        product.setTitle(request.getTitle().trim());
        product.setDescription(request.getDescription());
        product.setProductType(request.getProductType());
        product.setPricePaise(request.getPricePaise());
        product.setAccessDays(request.getAccessDays());
        product.setActive(true);

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    @Transactional
    public void mapProductToChapter(Long productId, Long chapterId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Product not found: " + productId)
                );

        Chapter chapter = chapterRepository.findById(chapterId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Chapter not found: " + chapterId)
                );

        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new IllegalArgumentException("Product is inactive");
        }

        if (product.getProductType() != ProductType.CHAPTER
                && product.getProductType() != ProductType.BUNDLE) {
            throw new IllegalArgumentException(
                    "Only CHAPTER or BUNDLE products can be mapped to chapters"
            );
        }

        if (!Boolean.TRUE.equals(chapter.getActive())) {
            throw new IllegalArgumentException("Chapter is inactive");
        }

        ProductChapterId mappingId =
                new ProductChapterId(productId, chapterId);

        if (productChapterRepository.existsById(mappingId)) {
            throw new IllegalArgumentException(
                    "Product is already mapped to this chapter"
            );
        }

        ProductChapter mapping = new ProductChapter(product, chapter);
        productChapterRepository.save(mapping);
    }

    @Transactional
    public void mapProductToSubject(Long productId, Long subjectId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Product not found: " + productId)
                );

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Subject not found: " + subjectId)
                );

        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new IllegalArgumentException("Product is inactive");
        }

        if (product.getProductType() != ProductType.SUBJECT
                && product.getProductType() != ProductType.BUNDLE) {
            throw new IllegalArgumentException(
                    "Only SUBJECT or BUNDLE products can be mapped to subjects"
            );
        }

        if (!Boolean.TRUE.equals(subject.getActive())) {
            throw new IllegalArgumentException("Subject is inactive");
        }

        ProductSubjectId mappingId =
                new ProductSubjectId(productId, subjectId);

        if (productSubjectRepository.existsById(mappingId)) {
            throw new IllegalArgumentException(
                    "Product is already mapped to this subject"
            );
        }

        ProductSubject mapping = new ProductSubject(product, subject);
        productSubjectRepository.save(mapping);
    }

    @Transactional
    public void mapProductToClass(Long productId, Long classId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Product not found: " + productId)
                );

        SchoolClass schoolClass = schoolClassRepository.findById(classId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Class not found: " + classId)
                );

        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new IllegalArgumentException("Product is inactive");
        }

        if (product.getProductType() != ProductType.MONTHLY_PASS
                && product.getProductType() != ProductType.ANNUAL_PASS) {
            throw new IllegalArgumentException(
                    "Only MONTHLY_PASS or ANNUAL_PASS products can be mapped to classes"
            );
        }

        if (!Boolean.TRUE.equals(schoolClass.getActive())) {
            throw new IllegalArgumentException("Class is inactive");
        }

        ProductClassId mappingId = new ProductClassId(productId, classId);

        if (productClassRepository.existsById(mappingId)) {
            throw new IllegalArgumentException(
                    "Product is already mapped to this class"
            );
        }

        ProductClass mapping = new ProductClass(product, schoolClass);
        productClassRepository.save(mapping);
    }

    private ProductResponse mapToResponse(Product product) {

        Map<Long, Chapter> chapterMap = new LinkedHashMap<>();

        // Add individually mapped chapters
        productChapterRepository.findByIdProductId(product.getId())
                .stream()
                .map(ProductChapter::getChapter)
                .forEach(chapter ->
                        chapterMap.put(chapter.getId(), chapter)
                );

        // Add chapters from mapped subjects
        productSubjectRepository.findByIdProductId(product.getId())
                .stream()
                .map(ProductSubject::getSubject)
                .forEach(subject -> {
                    List<Chapter> subjectChapters =
                            chapterRepository
                                    .findBySubjectIdAndActiveTrueOrderByChapterNumberAsc(
                                            subject.getId()
                                    );

                    subjectChapters.forEach(chapter ->
                            chapterMap.putIfAbsent(chapter.getId(), chapter)
                    );
                });

        // Expand class passes into all active chapters of all active subjects
        if (product.getProductType() == ProductType.MONTHLY_PASS
                || product.getProductType() == ProductType.ANNUAL_PASS) {

            List<ProductClass> classMappings =
                    productClassRepository.findByIdProductId(product.getId());

            for (ProductClass classMapping : classMappings) {
                Long classId = classMapping.getSchoolClass().getId();

                List<Subject> subjects =
                        subjectRepository.findBySchoolClassIdAndActiveTrue(classId);

                for (Subject subject : subjects) {
                    List<Chapter> chapters =
                            chapterRepository.findBySubjectIdAndActiveTrueOrderByChapterNumberAsc(
                                    subject.getId()
                            );

                    for (Chapter chapter : chapters) {
                        chapterMap.putIfAbsent(chapter.getId(), chapter);
                    }
                }
            }
        }

        List<ProductChapterResponse> chapters =
                chapterMap.values()
                        .stream()
                        .map(this::mapChapterToResponse)
                        .sorted(
                                Comparator.comparing(
                                        ProductChapterResponse::getChapterNumber,
                                        Comparator.nullsLast(
                                                Comparator.naturalOrder()
                                        )
                                )
                        )
                        .toList();

        return new ProductResponse(
                product.getId(),
                product.getTitle(),
                product.getDescription(),
                product.getProductType(),
                product.getPricePaise(),
                product.getAccessDays(),
                chapters
        );
    }

    @Transactional(readOnly = true)
    public java.util.Set<Long> getProductChapterIds(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        java.util.Set<Long> ids = new java.util.LinkedHashSet<>();
        productChapterRepository.findByIdProductId(productId)
                .stream().map(ProductChapter::getChapter)
                .filter(chapter -> Boolean.TRUE.equals(chapter.getActive()))
                .forEach(chapter -> ids.add(chapter.getId()));
        productSubjectRepository.findByIdProductId(productId)
                .stream().map(ProductSubject::getSubject)
                .forEach(subject -> chapterRepository
                        .findBySubjectIdAndActiveTrueOrderByChapterNumberAsc(subject.getId())
                        .forEach(chapter -> ids.add(chapter.getId())));
        if (product.getProductType() == ProductType.MONTHLY_PASS
                || product.getProductType() == ProductType.ANNUAL_PASS) {
            productClassRepository.findByIdProductId(productId)
                    .stream().map(ProductClass::getSchoolClass)
                    .forEach(schoolClass -> subjectRepository
                            .findBySchoolClassIdAndActiveTrue(schoolClass.getId())
                            .forEach(subject -> chapterRepository
                                    .findBySubjectIdAndActiveTrueOrderByChapterNumberAsc(subject.getId())
                                    .forEach(chapter -> ids.add(chapter.getId()))));
        }
        return ids;
    }
    private ProductChapterResponse mapChapterToResponse(Chapter chapter) {
        return new ProductChapterResponse(
                chapter.getId(),
                chapter.getTitle(),
                chapter.getChapterNumber(),
                chapter.getDescription(),
                Boolean.TRUE.equals(chapter.getFree()),
                chapter.getSubject().getId()
        );
    }
}
