-- ===========================================================================
-- Skema dasar LoanAPI.
--
-- Menggantikan pembuatan tabel oleh Hibernate ddl-auto=update. Nilai uang
-- disimpan sebagai DECIMAL(19,2), bukan INT: nominal rupiah dengan mudah
-- melampaui batas 2.147.483.647 milik INT, dan penjumlahan portofolio bahkan
-- meluap jauh sebelum itu.
-- ===========================================================================

CREATE TABLE customer (
    customer_id   INT          NOT NULL AUTO_INCREMENT,
    account_number VARCHAR(8)  NOT NULL,
    customer_name VARCHAR(150) NOT NULL,
    phone         VARCHAR(25)  NULL,
    address       VARCHAR(255) NULL,
    customer_type VARCHAR(20)  NOT NULL,
    PRIMARY KEY (customer_id),
    CONSTRAINT uk_customer_account_number UNIQUE (account_number)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE loan (
    loan_id     INT           NOT NULL AUTO_INCREMENT,
    customer_id INT           NOT NULL,
    amount      DECIMAL(19,2) NOT NULL,
    remain      DECIMAL(19,2) NOT NULL,
    start_date  DATE          NOT NULL,
    due_date    DATE          NOT NULL,
    tenor       VARCHAR(30)   NOT NULL,
    status      VARCHAR(20)   NOT NULL,
    version     BIGINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (loan_id),
    CONSTRAINT fk_loan_customer FOREIGN KEY (customer_id) REFERENCES customer (customer_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Penjadwal tunggakan menyapu berdasarkan status dan jatuh tempo setiap hari.
CREATE INDEX ix_loan_status_due_date ON loan (status, due_date);

CREATE TABLE payment (
    payment_id     INT           NOT NULL AUTO_INCREMENT,
    loan_id        INT           NOT NULL,
    amount         DECIMAL(19,2) NOT NULL,
    payment_date   DATE          NOT NULL,
    payment_method VARCHAR(30)   NOT NULL,
    PRIMARY KEY (payment_id),
    CONSTRAINT fk_payment_loan FOREIGN KEY (loan_id) REFERENCES loan (loan_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX ix_payment_payment_date ON payment (payment_date);

-- ---------------------------------------------------------------------------
-- Akun pemakai API.
--
-- Tidak ada akun bawaan yang ditanamkan di sini: hash sandi yang ter-commit
-- akan berlaku sama di setiap pemasangan. Akun petugas pertama dibuat saat
-- start pertama oleh BootstrapOfficerInitializer.
-- ---------------------------------------------------------------------------
CREATE TABLE app_user (
    user_id       INT          NOT NULL AUTO_INCREMENT,
    username      VARCHAR(60)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BIT(1)       NOT NULL DEFAULT 1,
    customer_id   INT          NULL,
    PRIMARY KEY (user_id),
    CONSTRAINT uk_app_user_username UNIQUE (username),
    CONSTRAINT uk_app_user_customer UNIQUE (customer_id),
    CONSTRAINT fk_app_user_customer FOREIGN KEY (customer_id) REFERENCES customer (customer_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
