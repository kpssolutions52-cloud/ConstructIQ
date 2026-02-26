-- Flyway V1 - Initial canonical schema for ConstructIQ
-- This schema is designed to work with the current JPA entities and the
-- broader canonical model described in docs/data-model.md.

-- Extensions (optional but common in Postgres environments)
-- Uncomment if you want uuid generation helpers, etc.
-- CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ======================================================================
-- Core reference tables
-- ======================================================================

CREATE TABLE IF NOT EXISTS project (
    project_id      UUID PRIMARY KEY,
    project_code    VARCHAR(64)  NOT NULL,
    name            VARCHAR(255) NOT NULL,
    location        VARCHAR(255),
    status          VARCHAR(32),
    source_system   VARCHAR(64),
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL
);

CREATE TABLE IF NOT EXISTS supplier (
    supplier_id        UUID PRIMARY KEY,
    erp_supplier_code  VARCHAR(64)  NOT NULL,
    name               VARCHAR(255) NOT NULL,
    aliases            TEXT,
    contact_name       VARCHAR(255),
    phone              VARCHAR(64),
    email              VARCHAR(255),
    address            TEXT,
    payment_terms      VARCHAR(255),
    tax_id             VARCHAR(64),
    active_flag        BOOLEAN      NOT NULL DEFAULT TRUE,
    source_system      VARCHAR(64),
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL
);

CREATE TABLE IF NOT EXISTS item (
    item_id         UUID PRIMARY KEY,
    erp_item_code   VARCHAR(64)  NOT NULL,
    description     TEXT         NOT NULL,
    unit_of_measure VARCHAR(32),
    category        VARCHAR(128),
    source_system   VARCHAR(64),
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL
);

-- ======================================================================
-- Pricing
-- ======================================================================

CREATE TABLE IF NOT EXISTS price_record (
    price_record_id  UUID PRIMARY KEY,
    item_id          UUID         NOT NULL,
    supplier_id      UUID         NOT NULL,
    unit_price       NUMERIC(18,4) NOT NULL,
    currency         VARCHAR(8)    NOT NULL,
    unit_of_measure  VARCHAR(32),
    effective_date   DATE          NOT NULL,
    expiry_date      DATE,
    source_type      VARCHAR(32)   NOT NULL,
    source_system    VARCHAR(64),
    source_reference JSONB,
    created_at       TIMESTAMPTZ   NOT NULL,
    updated_at       TIMESTAMPTZ   NOT NULL,
    CONSTRAINT fk_price_item FOREIGN KEY (item_id) REFERENCES item (item_id),
    CONSTRAINT fk_price_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (supplier_id)
);

-- ======================================================================
-- Invoices and payments
-- ======================================================================

CREATE TABLE IF NOT EXISTS invoice (
    invoice_id         UUID PRIMARY KEY,
    invoice_number     VARCHAR(128) NOT NULL,
    supplier_id        UUID         NOT NULL,
    project_id         UUID,
    invoice_date       DATE         NOT NULL,
    due_date           DATE,
    total_amount       NUMERIC(18,4) NOT NULL,
    tax_amount         NUMERIC(18,4),
    currency           VARCHAR(8)    NOT NULL,
    status             VARCHAR(32)   NOT NULL,
    source_system      VARCHAR(64),
    source_document_id UUID,
    created_at         TIMESTAMPTZ   NOT NULL,
    updated_at         TIMESTAMPTZ   NOT NULL,
    CONSTRAINT fk_invoice_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (supplier_id),
    CONSTRAINT fk_invoice_project FOREIGN KEY (project_id) REFERENCES project (project_id)
);

-- Useful index for case-insensitive invoice number search
CREATE INDEX IF NOT EXISTS idx_invoice_number_ci
    ON invoice (LOWER(invoice_number));

CREATE TABLE IF NOT EXISTS payment (
    payment_id    UUID PRIMARY KEY,
    supplier_id   UUID         NOT NULL,
    payment_date  DATE         NOT NULL,
    amount        NUMERIC(18,4) NOT NULL,
    currency      VARCHAR(8)    NOT NULL,
    payment_ref   VARCHAR(128),
    bank_account  VARCHAR(128),
    source_system VARCHAR(64),
    created_at    TIMESTAMPTZ   NOT NULL,
    updated_at    TIMESTAMPTZ   NOT NULL,
    CONSTRAINT fk_payment_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (supplier_id)
);

CREATE TABLE IF NOT EXISTS invoice_payment_link (
    invoice_id     UUID         NOT NULL,
    payment_id     UUID         NOT NULL,
    amount_applied NUMERIC(18,4) NOT NULL,
    CONSTRAINT pk_invoice_payment_link PRIMARY KEY (invoice_id, payment_id),
    CONSTRAINT fk_link_invoice FOREIGN KEY (invoice_id) REFERENCES invoice (invoice_id),
    CONSTRAINT fk_link_payment FOREIGN KEY (payment_id) REFERENCES payment (payment_id)
);

-- ======================================================================
-- Payroll summary (Phase 1 – aggregates only)
-- ======================================================================

CREATE TABLE IF NOT EXISTS payroll_summary (
    payroll_summary_id UUID PRIMARY KEY,
    period             VARCHAR(16) NOT NULL,
    project_id         UUID,
    site_id            UUID,
    site_name          VARCHAR(255),
    total_gross        NUMERIC(18,4) NOT NULL,
    total_net          NUMERIC(18,4) NOT NULL,
    employee_count     INTEGER      NOT NULL,
    source_system      VARCHAR(64),
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_payroll_project FOREIGN KEY (project_id) REFERENCES project (project_id)
);

-- ======================================================================
-- Documents
-- ======================================================================

CREATE TABLE IF NOT EXISTS document (
    document_id  UUID PRIMARY KEY,
    file_name    VARCHAR(255) NOT NULL,
    file_type    VARCHAR(32),
    doc_type     VARCHAR(64),
    blob_uri     TEXT         NOT NULL,
    source_system VARCHAR(64),
    project_id   UUID,
    supplier_id  UUID,
    invoice_id   UUID,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_document_project FOREIGN KEY (project_id) REFERENCES project (project_id),
    CONSTRAINT fk_document_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (supplier_id),
    CONSTRAINT fk_document_invoice FOREIGN KEY (invoice_id) REFERENCES invoice (invoice_id)
);

-- ======================================================================
-- Users and roles (RBAC)
-- ======================================================================

CREATE TABLE IF NOT EXISTS app_user (
    user_id       UUID PRIMARY KEY,
    aad_object_id VARCHAR(128) UNIQUE NOT NULL,
    email         VARCHAR(255) NOT NULL,
    display_name  VARCHAR(255),
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE IF NOT EXISTS role (
    role_id   UUID PRIMARY KEY,
    role_name VARCHAR(64) UNIQUE NOT NULL
);

CREATE TABLE IF NOT EXISTS user_role (
    user_id UUID NOT NULL,
    role_id UUID NOT NULL,
    CONSTRAINT pk_user_role PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES app_user (user_id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES role (role_id)
);

