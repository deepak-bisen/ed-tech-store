package com.edustore.api.seed;

import com.edustore.api.entity.Board;
import com.edustore.api.entity.Product;
import com.edustore.api.entity.SchoolClass;
import com.edustore.api.entity.Subject;
import com.edustore.api.entity.User;
import com.edustore.api.entity.enums.ProductType;
import com.edustore.api.entity.enums.Role;
import com.edustore.api.repository.BoardRepository;
import com.edustore.api.repository.ChapterRepository;
import com.edustore.api.repository.CouponRepository;
import com.edustore.api.repository.CouponRedemptionRepository;
import com.edustore.api.repository.EntitlementRepository;
import com.edustore.api.repository.OrderRepository;
import com.edustore.api.repository.PaymentRepository;
import com.edustore.api.repository.ProductChapterRepository;
import com.edustore.api.repository.ProductClassRepository;
import com.edustore.api.repository.ProductRepository;
import com.edustore.api.repository.ProductSubjectRepository;
import com.edustore.api.repository.SchoolClassRepository;
import com.edustore.api.repository.SubjectRepository;
import com.edustore.api.repository.UserRepository;
import com.edustore.api.repository.WebhookEventRepository;
import com.edustore.api.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Profiles;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "razorpay.webhook-secret=")
@ActiveProfiles("test")
class DemoDataSeederTest {
    private static final String BOARD_CODE = "DEMO-EDUSTORE-20B";
    private static final String CHAPTER_PRODUCT = "Demo 20B: Chapter Purchase";
    private static final String SUBJECT_PRODUCT = "Demo 20B: Mathematics Subject";
    private static final String MONTHLY_PRODUCT = "Demo 20B: Class 9 Monthly Pass";
    private static final String ANNUAL_PRODUCT = "Demo 20B: Class 10 Annual Pass";

    @Autowired private BoardRepository boardRepository;
    @Autowired private SchoolClassRepository schoolClassRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private ChapterRepository chapterRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductChapterRepository productChapterRepository;
    @Autowired private ProductSubjectRepository productSubjectRepository;
    @Autowired private ProductClassRepository productClassRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProductService productService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ApplicationContext applicationContext;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private WebhookEventRepository webhookEventRepository;
    @Autowired private CouponRepository couponRepository;
    @Autowired private CouponRedemptionRepository couponRedemptionRepository;
    @Autowired private EntitlementRepository entitlementRepository;

    @Test
    void firstRunCreatesCatalogueProductsMappingsAndAccountsWithoutCommerceRecords() {
        Map<String, String> properties = accountProperties();
        inRollbackTransaction(() -> {
            long ordersBefore = orderRepository.count();
            long paymentsBefore = paymentRepository.count();
            long eventsBefore = webhookEventRepository.count();
            long couponsBefore = couponRepository.count();
            long redemptionsBefore = couponRedemptionRepository.count();
            long entitlementsBefore = entitlementRepository.count();

            seeder(properties).run(null);

            Board board = boardRepository.findByCode(BOARD_CODE).orElseThrow();
            assertThat(board.getActive()).isTrue();
            List<SchoolClass> classes = schoolClassRepository.findByBoardId(board.getId());
            assertThat(classes).hasSize(2).allMatch(schoolClass -> Boolean.TRUE.equals(schoolClass.getActive()));
            assertThat(subjectRepository.findAll()).filteredOn(subject ->
                    subject.getSchoolClass().getBoard().getId().equals(board.getId()))
                    .hasSize(3).allMatch(subject -> Boolean.TRUE.equals(subject.getActive()));
            assertThat(chapterRepository.findAll()).filteredOn(chapter ->
                    chapter.getSubject().getSchoolClass().getBoard().getId().equals(board.getId()))
                    .hasSize(15).allMatch(chapter -> Boolean.TRUE.equals(chapter.getActive()));

            Subject mathematics = subjectRepository.findBySchoolClassIdAndCodeIgnoreCase(
                    classes.stream().filter(value -> value.getClassNumber() == 9).findFirst().orElseThrow().getId(),
                    "DEMO-MATH-20B"
            ).orElseThrow();
            Product chapterProduct = productByTitle(CHAPTER_PRODUCT);
            Product subjectProduct = productByTitle(SUBJECT_PRODUCT);
            Product monthlyProduct = productByTitle(MONTHLY_PRODUCT);
            Product annualProduct = productByTitle(ANNUAL_PRODUCT);

            assertThat(productChapterRepository.findByIdProductId(chapterProduct.getId()))
                    .extracting(mapping -> mapping.getChapter().getChapterNumber()).containsExactly(1);
            assertThat(productSubjectRepository.findByIdProductId(subjectProduct.getId()))
                    .extracting(mapping -> mapping.getSubject().getId()).containsExactly(mathematics.getId());
            assertThat(monthlyProduct.getProductType()).isEqualTo(ProductType.MONTHLY_PASS);
            assertThat(monthlyProduct.getActive()).isTrue();
            assertThat(monthlyProduct.getPricePaise()).isEqualTo(29_900L);
            assertThat(monthlyProduct.getAccessDays()).isEqualTo(30);
            assertThat(annualProduct.getProductType()).isEqualTo(ProductType.ANNUAL_PASS);
            assertThat(annualProduct.getActive()).isTrue();
            assertThat(annualProduct.getPricePaise()).isEqualTo(99_900L);
            assertThat(annualProduct.getAccessDays()).isEqualTo(365);
            assertThat(productClassRepository.findByIdProductId(monthlyProduct.getId()))
                    .extracting(mapping -> mapping.getSchoolClass().getClassNumber()).containsExactly(9);
            assertThat(productClassRepository.findByIdProductId(annualProduct.getId()))
                    .extracting(mapping -> mapping.getSchoolClass().getClassNumber()).containsExactly(10);

            assertThat(userRepository.findByEmail(properties.get("DEMO_ADMIN_EMAIL").toLowerCase()).orElseThrow().getRole())
                    .isEqualTo(Role.ADMIN);
            assertThat(userRepository.findByEmail(properties.get("DEMO_STUDENT_ONE_EMAIL").toLowerCase()).orElseThrow().getRole())
                    .isEqualTo(Role.STUDENT);
            assertThat(userRepository.findByEmail(properties.get("DEMO_STUDENT_TWO_EMAIL").toLowerCase()).orElseThrow().getRole())
                    .isEqualTo(Role.STUDENT);
            User newAdmin = userRepository.findByEmail(properties.get("DEMO_ADMIN_EMAIL").toLowerCase()).orElseThrow();
            assertThat(newAdmin.getPasswordHash()).isNotEqualTo(properties.get("DEMO_ADMIN_PASSWORD"));
            assertThat(passwordEncoder.matches(properties.get("DEMO_ADMIN_PASSWORD"), newAdmin.getPasswordHash())).isTrue();

            assertThat(orderRepository.count()).isEqualTo(ordersBefore);
            assertThat(paymentRepository.count()).isEqualTo(paymentsBefore);
            assertThat(webhookEventRepository.count()).isEqualTo(eventsBefore);
            assertThat(couponRepository.count()).isEqualTo(couponsBefore);
            assertThat(couponRedemptionRepository.count()).isEqualTo(redemptionsBefore);
            assertThat(entitlementRepository.count()).isEqualTo(entitlementsBefore);
            return null;
        });
    }

    @Test
    void secondRunDoesNotCreateDuplicateRecords() {
        Map<String, String> properties = accountProperties();
        inRollbackTransaction(() -> {
            DemoDataSeeder seeder = seeder(properties);
            seeder.run(null);
            seeder.run(null);

            Board board = boardRepository.findByCode(BOARD_CODE).orElseThrow();
            assertThat(boardRepository.findAll()).filteredOn(value -> BOARD_CODE.equals(value.getCode())).hasSize(1);
            assertThat(schoolClassRepository.findByBoardId(board.getId())).hasSize(2);
            assertThat(productRepository.findAllByTitleIgnoreCase(CHAPTER_PRODUCT)).hasSize(1);
            assertThat(productRepository.findAllByTitleIgnoreCase(SUBJECT_PRODUCT)).hasSize(1);
            assertThat(productRepository.findAllByTitleIgnoreCase(MONTHLY_PRODUCT)).hasSize(1);
            assertThat(productRepository.findAllByTitleIgnoreCase(ANNUAL_PRODUCT)).hasSize(1);
            assertThat(userRepository.findByEmail(properties.get("DEMO_ADMIN_EMAIL").toLowerCase())).isPresent();
            assertThat(chapterRepository.findAll()).filteredOn(chapter ->
                    chapter.getSubject().getSchoolClass().getBoard().getId().equals(board.getId())).hasSize(15);
            return null;
        });
    }

    @Test
    void existingAccountsKeepTheirPasswordAndProfileFields() {
        Map<String, String> properties = accountProperties();
        inRollbackTransaction(() -> {
            List<User> existingUsers = List.of(
                    existingUser(properties.get("DEMO_ADMIN_EMAIL").toLowerCase(), "Existing Admin Profile", Role.ADMIN),
                    existingUser(properties.get("DEMO_STUDENT_ONE_EMAIL").toLowerCase(), "Existing Student One", Role.STUDENT),
                    existingUser(properties.get("DEMO_STUDENT_TWO_EMAIL").toLowerCase(), "Existing Student Two", Role.STUDENT)
            );
            existingUsers.forEach(userRepository::save);
            List<String> passwordHashes = existingUsers.stream().map(User::getPasswordHash).toList();

            seeder(properties).run(null);

            for (int i = 0; i < existingUsers.size(); i++) {
                User saved = userRepository.findByEmail(existingUsers.get(i).getEmail()).orElseThrow();
                assertThat(saved.getFullName()).isEqualTo(existingUsers.get(i).getFullName());
                assertThat(saved.getPasswordHash()).isEqualTo(passwordHashes.get(i));
                assertThat(saved.getRole()).isEqualTo(existingUsers.get(i).getRole());
                assertThat(saved.getActive()).isTrue();
            }
            return null;
        });
    }

    @Test
    void existingAccountWithWrongRoleFailsBeforeCreatingSeedData() {
        Map<String, String> properties = accountProperties();
        inRollbackTransaction(() -> {
            User conflict = existingUser(properties.get("DEMO_ADMIN_EMAIL").toLowerCase(), "Preserve This Student", Role.STUDENT);
            userRepository.save(conflict);

            assertThatThrownBy(() -> seeder(properties).run(null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("incompatible role");
            assertThat(boardRepository.findByCode(BOARD_CODE)).isEmpty();
            assertThat(conflict.getRole()).isEqualTo(Role.STUDENT);
            assertThat(userRepository.findByEmail(conflict.getEmail()).orElseThrow().getFullName())
                    .isEqualTo("Preserve This Student");
            return null;
        });
    }

    @Test
    void conflictingReservedProductIsNotSilentlyChanged() {
        Map<String, String> properties = accountProperties();
        inRollbackTransaction(() -> {
            Product conflict = new Product();
            conflict.setTitle(CHAPTER_PRODUCT);
            conflict.setDescription("Chapter 1 of Demo Mathematics; suitable for demonstrating a subject upgrade.");
            conflict.setProductType(ProductType.CHAPTER);
            conflict.setPricePaise(1L);
            conflict.setActive(true);
            conflict = productRepository.save(conflict);
            Long conflictId = conflict.getId();

            assertThatThrownBy(() -> seeder(properties).run(null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("configuration or mapping mismatch");
            assertThat(productRepository.findById(conflictId).orElseThrow().getPricePaise()).isEqualTo(1L);
            assertThat(productChapterRepository.findByIdProductId(conflictId)).isEmpty();
            return null;
        });
    }

    @Test
    void unrelatedExistingRecordsRemainUnchanged() {
        Map<String, String> properties = accountProperties();
        inRollbackTransaction(() -> {
            Board unrelatedBoard = new Board();
            unrelatedBoard.setName("Existing Unrelated Board");
            unrelatedBoard.setCode("EXISTING-UNRELATED");
            unrelatedBoard.setDescription("Keep this record unchanged");
            unrelatedBoard.setActive(true);
            boardRepository.save(unrelatedBoard);

            Product unrelatedProduct = new Product();
            unrelatedProduct.setTitle("Existing Unrelated Product");
            unrelatedProduct.setDescription("Do not edit");
            unrelatedProduct.setProductType(ProductType.CHAPTER);
            unrelatedProduct.setPricePaise(777L);
            unrelatedProduct.setActive(true);
            productRepository.save(unrelatedProduct);

            seeder(properties).run(null);

            Board reloadedBoard = boardRepository.findByCode("EXISTING-UNRELATED").orElseThrow();
            Product reloadedProduct = productRepository.findById(unrelatedProduct.getId()).orElseThrow();
            assertThat(reloadedBoard.getName()).isEqualTo("Existing Unrelated Board");
            assertThat(reloadedBoard.getDescription()).isEqualTo("Keep this record unchanged");
            assertThat(reloadedProduct.getTitle()).isEqualTo("Existing Unrelated Product");
            assertThat(reloadedProduct.getPricePaise()).isEqualTo(777L);
            return null;
        });
    }

    @Test
    void missingAccountEnvironmentVariablesFailWithoutSeeding() {
        inRollbackTransaction(() -> {
            assertThatThrownBy(() -> seeder(Map.of()).run(null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("DEMO_ADMIN_EMAIL");
            assertThat(boardRepository.findByCode(BOARD_CODE)).isEmpty();
            return null;
        });
    }

    @Test
    void demoRunnerIsNotRegisteredWhenProfileIsInactive() {
        assertThat(applicationContext.getEnvironment().acceptsProfiles(Profiles.of("demo-seed"))).isFalse();
        assertThat(applicationContext.getBeansOfType(DemoDataSeeder.class)).isEmpty();
        assertThat(boardRepository.findByCode(BOARD_CODE)).isEmpty();
    }

    private DemoDataSeeder seeder(Map<String, String> properties) {
        MockEnvironment environment = new MockEnvironment();
        properties.forEach(environment::withProperty);
        return new DemoDataSeeder(
                boardRepository,
                schoolClassRepository,
                subjectRepository,
                chapterRepository,
                userRepository,
                productRepository,
                productChapterRepository,
                productSubjectRepository,
                productClassRepository,
                productService,
                passwordEncoder,
                environment
        );
    }

    private Product productByTitle(String title) {
        return productRepository.findAllByTitleIgnoreCase(title).stream().findFirst().orElseThrow();
    }

    private User existingUser(String email, String fullName, Role role) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setRole(role);
        user.setActive(true);
        return user;
    }

    private Map<String, String> accountProperties() {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        Map<String, String> values = new HashMap<>();
        values.put("DEMO_ADMIN_EMAIL", "Demo.Admin." + suffix + "@Example.test");
        values.put("DEMO_ADMIN_PASSWORD", UUID.randomUUID() + "A1!");
        values.put("DEMO_STUDENT_ONE_EMAIL", "Demo.Student.One." + suffix + "@Example.test");
        values.put("DEMO_STUDENT_ONE_PASSWORD", UUID.randomUUID() + "B2!");
        values.put("DEMO_STUDENT_TWO_EMAIL", "Demo.Student.Two." + suffix + "@Example.test");
        values.put("DEMO_STUDENT_TWO_PASSWORD", UUID.randomUUID() + "C3!");
        return values;
    }

    private <T> T inRollbackTransaction(Supplier<T> operation) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            T result = operation.get();
            status.setRollbackOnly();
            return result;
        });
    }
}