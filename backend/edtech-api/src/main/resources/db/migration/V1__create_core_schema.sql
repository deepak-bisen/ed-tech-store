
-- ============================================================
-- EduStore V1 - Core Schema
-- MySQL 8.0+
-- ============================================================

-- ----------------------------
-- USERS
-- ----------------------------
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT chk_users_role
        CHECK (role IN ('STUDENT', 'ADMIN'))
);

-- ----------------------------
-- BOARDS
-- ----------------------------
CREATE TABLE boards (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL UNIQUE,
    code VARCHAR(50) NOT NULL UNIQUE,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ----------------------------
-- CLASSES
-- ----------------------------
CREATE TABLE classes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    board_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    class_number INT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_classes_board
        FOREIGN KEY (board_id) REFERENCES boards(id),

    CONSTRAINT uq_classes_board_number
        UNIQUE (board_id, class_number),

    CONSTRAINT chk_class_number
        CHECK (class_number BETWEEN 1 AND 12)
);

-- ----------------------------
-- SUBJECTS
-- ----------------------------
CREATE TABLE subjects (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    class_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) NOT NULL,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_subjects_class
        FOREIGN KEY (class_id) REFERENCES classes(id),

    CONSTRAINT uq_subjects_class_code
        UNIQUE (class_id, code)
);

-- ----------------------------
-- CHAPTERS
-- ----------------------------
CREATE TABLE chapters (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    subject_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    chapter_number INT NOT NULL,
    description TEXT,
    pdf_path VARCHAR(500),
    is_free BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_chapters_subject
        FOREIGN KEY (subject_id) REFERENCES subjects(id),

    CONSTRAINT uq_chapters_subject_number
        UNIQUE (subject_id, chapter_number),

    CONSTRAINT chk_chapter_number
        CHECK (chapter_number >= 1)
);

-- ----------------------------
-- PRODUCTS
-- ----------------------------
CREATE TABLE products (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    product_type VARCHAR(30) NOT NULL,
    price_paise BIGINT NOT NULL,
    access_days INT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT chk_products_type
        CHECK (product_type IN (
            'CHAPTER',
            'SUBJECT',
            'BUNDLE',
            'MONTHLY_PASS',
            'ANNUAL_PASS'
        )),

    CONSTRAINT chk_products_price
        CHECK (price_paise >= 0),

    CONSTRAINT chk_products_access_days
        CHECK (access_days IS NULL OR access_days > 0)
);

-- ----------------------------
-- PRODUCT -> CHAPTER MAPPING
-- ----------------------------
CREATE TABLE product_chapters (
    product_id BIGINT NOT NULL,
    chapter_id BIGINT NOT NULL,

    PRIMARY KEY (product_id, chapter_id),

    CONSTRAINT fk_product_chapters_product
        FOREIGN KEY (product_id) REFERENCES products(id),

    CONSTRAINT fk_product_chapters_chapter
        FOREIGN KEY (chapter_id) REFERENCES chapters(id)
);

-- ----------------------------
-- PRODUCT -> SUBJECT MAPPING
-- ----------------------------
CREATE TABLE product_subjects (
    product_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,

    PRIMARY KEY (product_id, subject_id),

    CONSTRAINT fk_product_subjects_product
        FOREIGN KEY (product_id) REFERENCES products(id),

    CONSTRAINT fk_product_subjects_subject
        FOREIGN KEY (subject_id) REFERENCES subjects(id)
);

-- ----------------------------
-- PRODUCT -> CLASS MAPPING
-- Used for monthly/annual class passes
-- ----------------------------
CREATE TABLE product_classes (
    product_id BIGINT NOT NULL,
    class_id BIGINT NOT NULL,

    PRIMARY KEY (product_id, class_id),

    CONSTRAINT fk_product_classes_product
        FOREIGN KEY (product_id) REFERENCES products(id),

    CONSTRAINT fk_product_classes_class
        FOREIGN KEY (class_id) REFERENCES classes(id)
);

-- ----------------------------
-- INDEXES
-- ----------------------------
CREATE INDEX idx_classes_board
    ON classes(board_id);

CREATE INDEX idx_subjects_class
    ON subjects(class_id);

CREATE INDEX idx_chapters_subject
    ON chapters(subject_id);

CREATE INDEX idx_products_type_active
    ON products(product_type, is_active);

CREATE INDEX idx_product_chapters_chapter
    ON product_chapters(chapter_id);

CREATE INDEX idx_product_subjects_subject
    ON product_subjects(subject_id);

CREATE INDEX idx_product_classes_class
    ON product_classes(class_id);
