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
