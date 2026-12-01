package com.edustore.api.seed;

import com.edustore.api.dto.product.CreateProductRequest;
import com.edustore.api.dto.product.ProductResponse;
import com.edustore.api.entity.Board;
import com.edustore.api.entity.Chapter;
import com.edustore.api.entity.Product;
import com.edustore.api.entity.ProductChapter;
import com.edustore.api.entity.ProductClass;
import com.edustore.api.entity.ProductSubject;
import com.edustore.api.entity.SchoolClass;
import com.edustore.api.entity.Subject;
import com.edustore.api.entity.User;
import com.edustore.api.entity.enums.ProductType;
import com.edustore.api.entity.enums.Role;
import com.edustore.api.repository.BoardRepository;
import com.edustore.api.repository.ChapterRepository;
import com.edustore.api.repository.ProductChapterRepository;
import com.edustore.api.repository.ProductClassRepository;
import com.edustore.api.repository.ProductRepository;
import com.edustore.api.repository.ProductSubjectRepository;
import com.edustore.api.repository.SchoolClassRepository;
import com.edustore.api.repository.SubjectRepository;
import com.edustore.api.repository.UserRepository;
import com.edustore.api.service.ProductService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
@Profile("demo-seed")
public class DemoDataSeeder implements ApplicationRunner {
    private static final String BOARD_CODE = "DEMO-EDUSTORE-20B";
    private static final String BOARD_NAME = "EduStore Demo Board 20B";
    private static final String BOARD_DESCRIPTION = "Assignment demonstration catalogue.";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final BoardRepository boardRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SubjectRepository subjectRepository;
    private final ChapterRepository chapterRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductChapterRepository productChapterRepository;
    private final ProductSubjectRepository productSubjectRepository;
    private final ProductClassRepository productClassRepository;
    private final ProductService productService;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public DemoDataSeeder(
            BoardRepository boardRepository,
            SchoolClassRepository schoolClassRepository,
            SubjectRepository subjectRepository,
            ChapterRepository chapterRepository,
            UserRepository userRepository,
            ProductRepository productRepository,
            ProductChapterRepository productChapterRepository,
            ProductSubjectRepository productSubjectRepository,
            ProductClassRepository productClassRepository,
            ProductService productService,
            PasswordEncoder passwordEncoder,
            Environment environment
    ) {
        this.boardRepository = boardRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.subjectRepository = subjectRepository;
        this.chapterRepository = chapterRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.productChapterRepository = productChapterRepository;
        this.productSubjectRepository = productSubjectRepository;
        this.productClassRepository = productClassRepository;
        this.productService = productService;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<SeedAccount> accounts = readAndValidateAccounts();
        validateExistingAccounts(accounts);

        Board board = ensureBoard();
        SchoolClass classNine = ensureClass(board, 9, "Demo Class 9");
        SchoolClass classTen = ensureClass(board, 10, "Demo Class 10");

        Subject mathematics = ensureSubject(classNine, "DEMO-MATH-20B", "Demo Mathematics");
        Subject science = ensureSubject(classNine, "DEMO-SCIENCE-20B", "Demo Science");
        Subject english = ensureSubject(classTen, "DEMO-ENGLISH-20B", "Demo English");

        List<Chapter> mathematicsChapters = ensureChapters(mathematics);
        ensureChapters(science);
        ensureChapters(english);

        ensureProduct(
                "Demo 20B: Chapter Purchase",
                "Chapter 1 of Demo Mathematics; suitable for demonstrating a subject upgrade.",
                ProductType.CHAPTER,
                4_900L,
                null,
                MappingType.CHAPTER,
                mathematicsChapters.getFirst().getId()
        );
        ensureProduct(
                "Demo 20B: Mathematics Subject",
                "All five chapters of Demo Mathematics.",
                ProductType.SUBJECT,
                19_900L,
                null,
                MappingType.SUBJECT,
                mathematics.getId()
        );
        ensureProduct(
                "Demo 20B: Class 9 Monthly Pass",
                "Access to active chapters in Demo Class 9 for 30 days after capture.",
                ProductType.MONTHLY_PASS,
                29_900L,
                30,
                MappingType.CLASS,
                classNine.getId()
        );
        ensureProduct(
                "Demo 20B: Class 10 Annual Pass",
                "Access to active chapters in Demo Class 10 for 365 days after capture.",
                ProductType.ANNUAL_PASS,
                99_900L,
                365,
                MappingType.CLASS,
                classTen.getId()
        );

        accounts.forEach(this::createAccountIfMissing);
    }

    private List<SeedAccount> readAndValidateAccounts() {
        List<SeedAccount> accounts = List.of(
                readAccount("DEMO_ADMIN_EMAIL", "DEMO_ADMIN_PASSWORD", "EduStore Demo Admin", Role.ADMIN),
                readAccount("DEMO_STUDENT_ONE_EMAIL", "DEMO_STUDENT_ONE_PASSWORD", "Demo Student One", Role.STUDENT),
                readAccount("DEMO_STUDENT_TWO_EMAIL", "DEMO_STUDENT_TWO_PASSWORD", "Demo Student Two", Role.STUDENT)
        );

        Set<String> emails = new HashSet<>();
        for (SeedAccount account : accounts) {
            if (!emails.add(account.email())) {
                throw new IllegalStateException("Each demo account must use a distinct email address");
            }
        }
        return accounts;
    }

    private SeedAccount readAccount(String emailKey, String passwordKey, String fullName, Role role) {
        String configuredEmail = environment.getProperty(emailKey);
        String configuredPassword = environment.getProperty(passwordKey);
        if (configuredEmail == null || configuredEmail.isBlank()) {
            throw new IllegalStateException("Required demo-seed environment variable is missing: " + emailKey);
        }
        if (configuredPassword == null || configuredPassword.isBlank()) {
            throw new IllegalStateException("Required demo-seed environment variable is missing: " + passwordKey);
        }

        String email = configuredEmail.trim().toLowerCase(Locale.ROOT);
        if (email.length() > 150 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalStateException("Demo account email is invalid for environment variable: " + emailKey);
        }
        if (configuredPassword.length() < 8
                || configuredPassword.length() > 72
                || configuredPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "Demo account password must be 8–72 characters and at most 72 UTF-8 bytes: " + passwordKey
            );
        }
        return new SeedAccount(email, configuredPassword, fullName, role);
    }

    private void validateExistingAccounts(List<SeedAccount> accounts) {
        for (SeedAccount account : accounts) {
            userRepository.findByEmail(account.email()).ifPresent(existing -> {
                if (existing.getRole() != account.role()) {
                    throw new IllegalStateException(
                            "Existing demo account has an incompatible role: " + account.email()
                    );
                }
                if (!Boolean.TRUE.equals(existing.getActive())) {
                    throw new IllegalStateException(
                            "Existing demo account is inactive and cannot be used: " + account.email()
                    );
                }
            });
        }
    }

    private Board ensureBoard() {
        Board board = boardRepository.findByCodeIgnoreCase(BOARD_CODE).orElse(null);
        if (board != null) {
            requireCompatible(
                    Objects.equals(board.getCode(), BOARD_CODE)
                            && Objects.equals(board.getName(), BOARD_NAME)
                            && Objects.equals(board.getDescription(), BOARD_DESCRIPTION)
                            && Boolean.TRUE.equals(board.getActive()),
                    "board " + BOARD_CODE
            );
            return board;
        }
        if (boardRepository.findByNameIgnoreCase(BOARD_NAME).isPresent()) {
            throw new IllegalStateException("Reserved demo board name is already used by another board");
        }

        Board created = new Board();
        created.setName(BOARD_NAME);
        created.setCode(BOARD_CODE);
        created.setDescription(BOARD_DESCRIPTION);
        created.setActive(true);
        return boardRepository.save(created);
    }

    private SchoolClass ensureClass(Board board, int classNumber, String name) {
        SchoolClass schoolClass = schoolClassRepository
                .findByBoardIdAndClassNumber(board.getId(), classNumber)
                .orElse(null);
        if (schoolClass != null) {
            requireCompatible(
                    Objects.equals(schoolClass.getName(), name)
                            && Boolean.TRUE.equals(schoolClass.getActive()),
                    "class " + classNumber + " under " + BOARD_CODE
            );
            return schoolClass;
        }

        SchoolClass created = new SchoolClass();
        created.setBoard(board);
        created.setClassNumber(classNumber);
        created.setName(name);
        created.setActive(true);
        return schoolClassRepository.save(created);
    }

    private Subject ensureSubject(SchoolClass schoolClass, String code, String name) {
        String description = "Assignment demo subject: " + name + ".";
        Subject subject = subjectRepository
                .findBySchoolClassIdAndCodeIgnoreCase(schoolClass.getId(), code)
                .orElse(null);
        if (subject != null) {
            requireCompatible(
                    Objects.equals(subject.getCode(), code)
                            && Objects.equals(subject.getName(), name)
                            && Objects.equals(subject.getDescription(), description)
                            && Boolean.TRUE.equals(subject.getActive()),
                    "subject " + code
            );
            return subject;
        }

        Subject created = new Subject();
        created.setSchoolClass(schoolClass);
        created.setCode(code);
        created.setName(name);
        created.setDescription(description);
        created.setActive(true);
        return subjectRepository.save(created);
    }

    private List<Chapter> ensureChapters(Subject subject) {
        List<Chapter> chapters = new ArrayList<>();
        for (int chapterNumber = 1; chapterNumber <= 5; chapterNumber++) {
            String title = subject.getName() + " Chapter " + chapterNumber;
            String description = "Assignment demo notes for " + title + ".";
            Chapter chapter = chapterRepository
                    .findBySubjectIdAndChapterNumber(subject.getId(), chapterNumber)
                    .orElse(null);
            if (chapter != null) {
                requireCompatible(
                        Objects.equals(chapter.getTitle(), title)
                                && Objects.equals(chapter.getDescription(), description)
                                && Boolean.TRUE.equals(chapter.getActive()),
                        "chapter " + chapterNumber + " in " + subject.getCode()
                );
            } else {
                chapter = new Chapter();
                chapter.setSubject(subject);
                chapter.setTitle(title);
                chapter.setChapterNumber(chapterNumber);
                chapter.setDescription(description);
                chapter.setFree(false);
                chapter.setActive(true);
                chapter = chapterRepository.save(chapter);
            }
            chapters.add(chapter);
        }
        return chapters;
    }

    private void ensureProduct(
            String title,
            String description,
            ProductType productType,
            long pricePaise,
            Integer accessDays,
            MappingType mappingType,
            Long mappingId
    ) {
        List<Product> matches = productRepository.findAllByTitleIgnoreCase(title);
        if (matches.size() > 1) {
            throw new IllegalStateException("Multiple products use reserved demo title: " + title);
        }
        if (!matches.isEmpty()) {
            requireProductCompatible(matches.getFirst(), title, description, productType, pricePaise, accessDays,
                    mappingType, mappingId);
            return;
        }

        CreateProductRequest request = new CreateProductRequest();
        request.setTitle(title);
        request.setDescription(description);
        request.setProductType(productType);
        request.setPricePaise(pricePaise);
        request.setAccessDays(accessDays);
        ProductResponse created = productService.createProduct(request);
        switch (mappingType) {
            case CHAPTER -> productService.mapProductToChapter(created.getId(), mappingId);
            case SUBJECT -> productService.mapProductToSubject(created.getId(), mappingId);
            case CLASS -> productService.mapProductToClass(created.getId(), mappingId);
        }

        Product saved = productRepository.findById(created.getId())
                .orElseThrow(() -> new IllegalStateException("Created demo product was not persisted: " + title));
        requireProductCompatible(saved, title, description, productType, pricePaise, accessDays, mappingType, mappingId);
    }

    private void requireProductCompatible(
            Product product,
            String title,
            String description,
            ProductType productType,
            long pricePaise,
            Integer accessDays,
            MappingType mappingType,
            Long mappingId
    ) {
        boolean productMatches = Objects.equals(product.getTitle(), title)
                && Objects.equals(product.getDescription(), description)
                && product.getProductType() == productType
                && Objects.equals(product.getPricePaise(), pricePaise)
                && Objects.equals(product.getAccessDays(), accessDays)
                && Boolean.TRUE.equals(product.getActive());
        Set<Long> chapterIds = productChapterRepository.findByIdProductId(product.getId()).stream()
                .map(ProductChapter::getChapter)
                .map(Chapter::getId)
                .collect(Collectors.toSet());
        Set<Long> subjectIds = productSubjectRepository.findByIdProductId(product.getId()).stream()
                .map(ProductSubject::getSubject)
                .map(Subject::getId)
                .collect(Collectors.toSet());
        Set<Long> classIds = productClassRepository.findByIdProductId(product.getId()).stream()
                .map(ProductClass::getSchoolClass)
                .map(SchoolClass::getId)
                .collect(Collectors.toSet());

        Set<Long> expectedChapters = mappingType == MappingType.CHAPTER ? Set.of(mappingId) : Set.of();
        Set<Long> expectedSubjects = mappingType == MappingType.SUBJECT ? Set.of(mappingId) : Set.of();
        Set<Long> expectedClasses = mappingType == MappingType.CLASS ? Set.of(mappingId) : Set.of();
        requireCompatible(
                productMatches
                        && chapterIds.equals(expectedChapters)
                        && subjectIds.equals(expectedSubjects)
                        && classIds.equals(expectedClasses),
                "product " + title + " (configuration or mapping mismatch)"
        );
    }

    private void createAccountIfMissing(SeedAccount account) {
        if (userRepository.findByEmail(account.email()).isPresent()) {
            return;
        }
        User user = new User();
        user.setFullName(account.fullName());
        user.setEmail(account.email());
        user.setPasswordHash(passwordEncoder.encode(account.password()));
        user.setRole(account.role());
        user.setActive(true);
        userRepository.save(user);
    }

    private void requireCompatible(boolean compatible, String record) {
        if (!compatible) {
            throw new IllegalStateException("Reserved demo record conflicts with expected configuration: " + record);
        }
    }

    private enum MappingType {
        CHAPTER,
        SUBJECT,
        CLASS
    }

    private record SeedAccount(String email, String password, String fullName, Role role) {
    }
}