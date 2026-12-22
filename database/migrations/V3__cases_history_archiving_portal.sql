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
