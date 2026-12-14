-- =====================================================================
-- Client Manager: complete database schema (one file, for phpMyAdmin)
-- =====================================================================
-- Works with XAMPP's MySQL (MariaDB 10.4+) and with MySQL 8.x.
--
-- How to use (XAMPP):
--   1. Start "MySQL" in the XAMPP Control Panel.
--   2. Open http://localhost/phpmyadmin -> Import -> choose this file -> Go.
--   3. (Optional) Import seed.sql for demo data.
--
-- You do NOT have to import this file: the backend creates the same tables
-- automatically on first start (Flyway, from database/migrations/).
-- This file is the same as migrations V1 + V2 + V3 combined. If you change the
-- schema, add a new migration file (V4__...) and update this file too.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS clientapp CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE clientapp;

-- ---------- migrations/V1__initial_schema.sql ----------
-- Works on MySQL 8.x and MariaDB 10.4+ (XAMPP).
-- Multi-tenant client management schema.
-- Every tenant-owned table has firm_id. Composite foreign keys (x_id, firm_id)
-- make cross-tenant relationships impossible at the database level.

CREATE TABLE firms (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(150) NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE users (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    firm_id            BIGINT       NOT NULL,
    email              VARCHAR(254) NOT NULL,
    password_hash      VARCHAR(100) NOT NULL,
    full_name          VARCHAR(150) NOT NULL,
    role               VARCHAR(20)  NOT NULL,
    enabled            BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_login_count INT          NOT NULL DEFAULT 0,
    locked_until       DATETIME(6)  NULL,
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_id_firm UNIQUE (id, firm_id),
    CONSTRAINT fk_users_firm FOREIGN KEY (firm_id) REFERENCES firms (id),
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'MEMBER'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_users_firm ON users (firm_id, full_name);

CREATE TABLE invitations (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    firm_id     BIGINT       NOT NULL,
    email       VARCHAR(254) NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    token_hash  CHAR(64)     NOT NULL,
    invited_by  BIGINT       NOT NULL,
    expires_at  DATETIME(6)  NOT NULL,
    accepted_at DATETIME(6)  NULL,
    revoked_at  DATETIME(6)  NULL,
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_invitations_token UNIQUE (token_hash),
    CONSTRAINT fk_invitations_firm FOREIGN KEY (firm_id) REFERENCES firms (id),
    CONSTRAINT fk_invitations_inviter FOREIGN KEY (invited_by, firm_id) REFERENCES users (id, firm_id),
    CONSTRAINT ck_invitations_role CHECK (role IN ('ADMIN', 'MEMBER'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_invitations_firm_email ON invitations (firm_id, email);

CREATE TABLE clients (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    firm_id     BIGINT       NOT NULL,
    name        VARCHAR(150) NOT NULL,
    company     VARCHAR(150) NULL,
    email       VARCHAR(254) NULL,
    phone       VARCHAR(40)  NULL,
    address     VARCHAR(500) NULL,
    notes       TEXT         NULL,
    status      VARCHAR(20)  NOT NULL,
    created_by  BIGINT       NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_clients_id_firm UNIQUE (id, firm_id),
    CONSTRAINT fk_clients_firm FOREIGN KEY (firm_id) REFERENCES firms (id),
    CONSTRAINT fk_clients_creator FOREIGN KEY (created_by, firm_id) REFERENCES users (id, firm_id),
    CONSTRAINT ck_clients_status CHECK (status IN ('LEAD', 'ACTIVE', 'INACTIVE'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_clients_firm_name ON clients (firm_id, name);
CREATE INDEX ix_clients_firm_company ON clients (firm_id, company);
CREATE INDEX ix_clients_firm_status ON clients (firm_id, status);
CREATE INDEX ix_clients_firm_updated ON clients (firm_id, updated_at);

CREATE TABLE client_tags (
    client_id BIGINT      NOT NULL,
    tag       VARCHAR(40) NOT NULL,
    PRIMARY KEY (client_id, tag),
    CONSTRAINT fk_client_tags_client FOREIGN KEY (client_id) REFERENCES clients (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_client_tags_tag ON client_tags (tag);

CREATE TABLE client_notes (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    firm_id     BIGINT      NOT NULL,
    client_id   BIGINT      NOT NULL,
    author_id   BIGINT      NOT NULL,
    body        TEXT        NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_client_notes_client FOREIGN KEY (client_id, firm_id) REFERENCES clients (id, firm_id) ON DELETE CASCADE,
    CONSTRAINT fk_client_notes_author FOREIGN KEY (author_id, firm_id) REFERENCES users (id, firm_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_client_notes_client ON client_notes (firm_id, client_id, created_at);

-- Audit log: append-only. No FK to clients so that deletion records survive.
CREATE TABLE audit_logs (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    firm_id       BIGINT       NOT NULL,
    actor_user_id BIGINT       NOT NULL,
    actor_name    VARCHAR(150) NOT NULL,
    actor_email   VARCHAR(254) NOT NULL,
    action        VARCHAR(40)  NOT NULL,
    entity_type   VARCHAR(40)  NOT NULL,
    entity_id     BIGINT       NOT NULL,
    entity_label  VARCHAR(150) NOT NULL,
    changes       TEXT         NULL,
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_audit_logs_firm FOREIGN KEY (firm_id) REFERENCES firms (id),
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_user_id, firm_id) REFERENCES users (id, firm_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_audit_logs_firm_created ON audit_logs (firm_id, created_at);
CREATE INDEX ix_audit_logs_firm_entity ON audit_logs (firm_id, entity_type, entity_id);

-- ---------- migrations/V2__spring_session.sql ----------
-- Spring Session JDBC tables (copied from spring-session-jdbc schema-mysql.sql)
-- Change from upstream: PRINCIPAL_NAME widened to 255 because the principal name is the user email.
CREATE TABLE SPRING_SESSION (
	PRIMARY_ID CHAR(36) NOT NULL,
	SESSION_ID CHAR(36) NOT NULL,
	CREATION_TIME BIGINT NOT NULL,
	LAST_ACCESS_TIME BIGINT NOT NULL,
	MAX_INACTIVE_INTERVAL INT NOT NULL,
	EXPIRY_TIME BIGINT NOT NULL,
	PRINCIPAL_NAME VARCHAR(255),
	CONSTRAINT SPRING_SESSION_PK PRIMARY KEY (PRIMARY_ID)
) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE UNIQUE INDEX SPRING_SESSION_IX1 ON SPRING_SESSION (SESSION_ID);
CREATE INDEX SPRING_SESSION_IX2 ON SPRING_SESSION (EXPIRY_TIME);
CREATE INDEX SPRING_SESSION_IX3 ON SPRING_SESSION (PRINCIPAL_NAME);

CREATE TABLE SPRING_SESSION_ATTRIBUTES (
	SESSION_PRIMARY_ID CHAR(36) NOT NULL,
	ATTRIBUTE_NAME VARCHAR(200) NOT NULL,
	ATTRIBUTE_BYTES BLOB NOT NULL,
	CONSTRAINT SPRING_SESSION_ATTRIBUTES_PK PRIMARY KEY (SESSION_PRIMARY_ID, ATTRIBUTE_NAME),
	CONSTRAINT SPRING_SESSION_ATTRIBUTES_FK FOREIGN KEY (SESSION_PRIMARY_ID) REFERENCES SPRING_SESSION(PRIMARY_ID) ON DELETE CASCADE
) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------- migrations/V3__cases_history_archiving_portal.sql ----------
-- V3: cases, case types, case history, archiving and client portal logins.
-- Works on MySQL 8.x and MariaDB 10.4+ (XAMPP).
-- Same rules as V1: every tenant-owned table has firm_id, and composite foreign keys
-- (x_id, firm_id) stop the database from linking one firm's rows to another firm's rows.

-- ---------- Archiving clients (archive/restore instead of delete) ----------
ALTER TABLE clients ADD COLUMN archived_at DATETIME(6) NULL;
CREATE INDEX ix_clients_firm_archived ON clients (firm_id, archived_at);

-- ---------- Client portal: a CLIENT login is linked to exactly one client record ----------
ALTER TABLE users ADD COLUMN client_id BIGINT NULL;
ALTER TABLE users DROP CONSTRAINT ck_users_role;
ALTER TABLE users ADD CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'MEMBER', 'CLIENT'));
-- A CLIENT user must point at a client; staff users must not.
ALTER TABLE users ADD CONSTRAINT ck_users_client_link CHECK (
    (role = 'CLIENT' AND client_id IS NOT NULL) OR (role <> 'CLIENT' AND client_id IS NULL));
ALTER TABLE users ADD CONSTRAINT fk_users_client FOREIGN KEY (client_id, firm_id) REFERENCES clients (id, firm_id);

ALTER TABLE invitations ADD COLUMN client_id BIGINT NULL;
ALTER TABLE invitations DROP CONSTRAINT ck_invitations_role;
ALTER TABLE invitations ADD CONSTRAINT ck_invitations_role CHECK (role IN ('ADMIN', 'MEMBER', 'CLIENT'));
ALTER TABLE invitations ADD CONSTRAINT ck_invitations_client_link CHECK (
    (role = 'CLIENT' AND client_id IS NOT NULL) OR (role <> 'CLIENT' AND client_id IS NULL));
ALTER TABLE invitations ADD CONSTRAINT fk_invitations_client FOREIGN KEY (client_id, firm_id) REFERENCES clients (id, firm_id);

-- ---------- Case types (per firm, managed by Admins) ----------
CREATE TABLE case_types (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    firm_id     BIGINT       NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_case_types_id_firm UNIQUE (id, firm_id),
    CONSTRAINT uk_case_types_firm_name UNIQUE (firm_id, name),
    CONSTRAINT fk_case_types_firm FOREIGN KEY (firm_id) REFERENCES firms (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------- Cases ----------
-- reference is the human-readable id (e.g. CASE-2026-0001), unique within a firm.
CREATE TABLE cases (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    firm_id              BIGINT       NOT NULL,
    reference            VARCHAR(20)  NOT NULL,
    client_id            BIGINT       NOT NULL,
    case_type_id         BIGINT       NOT NULL,
    title                VARCHAR(200) NOT NULL,
    description          TEXT         NULL,
    status               VARCHAR(20)  NOT NULL,
    assigned_to          BIGINT       NULL,
    due_date             DATE         NULL,
    archived_at          DATETIME(6)  NULL,
    archived_with_client BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by           BIGINT       NOT NULL,
    version              BIGINT       NOT NULL DEFAULT 0,
    created_at           DATETIME(6)  NOT NULL,
    updated_at           DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_cases_id_firm UNIQUE (id, firm_id),
    CONSTRAINT uk_cases_firm_reference UNIQUE (firm_id, reference),
    CONSTRAINT fk_cases_firm FOREIGN KEY (firm_id) REFERENCES firms (id),
    CONSTRAINT fk_cases_client FOREIGN KEY (client_id, firm_id) REFERENCES clients (id, firm_id),
    CONSTRAINT fk_cases_type FOREIGN KEY (case_type_id, firm_id) REFERENCES case_types (id, firm_id),
    CONSTRAINT fk_cases_assignee FOREIGN KEY (assigned_to, firm_id) REFERENCES users (id, firm_id),
    CONSTRAINT fk_cases_creator FOREIGN KEY (created_by, firm_id) REFERENCES users (id, firm_id),
    CONSTRAINT ck_cases_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'AWAITING_CLIENT', 'COMPLETED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_cases_firm_client ON cases (firm_id, client_id);
CREATE INDEX ix_cases_firm_status ON cases (firm_id, status);
CREATE INDEX ix_cases_firm_updated ON cases (firm_id, updated_at);
CREATE INDEX ix_cases_firm_archived ON cases (firm_id, archived_at);

-- One counter row per firm and year, used to hand out the next case reference safely
-- (the UPDATE locks the row, so two people creating cases at once get different numbers).
CREATE TABLE case_reference_counters (
    firm_id    BIGINT NOT NULL,
    ref_year   INT    NOT NULL,
    last_number INT    NOT NULL,
    PRIMARY KEY (firm_id, ref_year),
    CONSTRAINT fk_case_ref_counters_firm FOREIGN KEY (firm_id) REFERENCES firms (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------- Case history (append-only timeline) ----------
-- visible_to_client decides what a CLIENT login sees in the portal.
CREATE TABLE case_events (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    firm_id           BIGINT       NOT NULL,
    case_id           BIGINT       NOT NULL,
    actor_user_id     BIGINT       NOT NULL,
    actor_name        VARCHAR(150) NOT NULL,
    event_type        VARCHAR(30)  NOT NULL,
    details           TEXT         NULL,
    visible_to_client BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_case_events_case FOREIGN KEY (case_id, firm_id) REFERENCES cases (id, firm_id),
    CONSTRAINT fk_case_events_actor FOREIGN KEY (actor_user_id, firm_id) REFERENCES users (id, firm_id),
    CONSTRAINT ck_case_events_type CHECK (event_type IN
        ('CREATED', 'UPDATED', 'STATUS_CHANGED', 'ASSIGNED', 'NOTE', 'ARCHIVED', 'RESTORED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_case_events_case ON case_events (firm_id, case_id, created_at);
