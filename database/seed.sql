-- =====================================================================
-- Client Manager: demo data (optional)
-- =====================================================================
-- Import AFTER the tables exist (after schema.sql, or after the backend has
-- started once). Only for local development and demos: never in production.
--
-- Demo logins (password for all: Password123)
--   Firm "Harbour Accounting":  admin@harbour.test (Admin), member@harbour.test (Member)
--   Firm "Bondi Legal":         admin@bondi.test   (Admin)
-- Use the two firms to see tenant isolation: Bondi users cannot see Harbour clients.
-- =====================================================================

USE clientapp;

INSERT INTO firms (id, name, created_at) VALUES
  (1, 'Harbour Accounting', NOW(6)),
  (2, 'Bondi Legal',        NOW(6));

-- BCrypt (cost 12) hash of "Password123"
INSERT INTO users (id, firm_id, email, password_hash, full_name, role, enabled, failed_login_count, created_at, updated_at) VALUES
  (1, 1, 'admin@harbour.test',  '$2a$12$hyzwaXHpjtY5YFqOCbcGM.dsU6qQBSQQl4ZlFv1kKV5jW52XMWPRu', 'Alice Admin',  'ADMIN',  TRUE, 0, NOW(6), NOW(6)),
  (2, 1, 'member@harbour.test', '$2a$12$hyzwaXHpjtY5YFqOCbcGM.dsU6qQBSQQl4ZlFv1kKV5jW52XMWPRu', 'Mia Member',   'MEMBER', TRUE, 0, NOW(6), NOW(6)),
  (3, 2, 'admin@bondi.test',    '$2a$12$hyzwaXHpjtY5YFqOCbcGM.dsU6qQBSQQl4ZlFv1kKV5jW52XMWPRu', 'Ben Barrister','ADMIN',  TRUE, 0, NOW(6), NOW(6));

INSERT INTO clients (id, firm_id, name, company, email, phone, address, notes, status, created_by, version, created_at, updated_at) VALUES
  (1, 1, 'John Smith',  'Smith & Co Pty Ltd',  'john@smithco.test',  '+61 2 9000 1234', '1 George St, Sydney NSW 2000',     'Prefers phone calls in the morning.', 'ACTIVE',   1, 0, NOW(6), NOW(6)),
  (2, 1, 'Mary Wong',   'Opera House Ltd',     'mary@opera.test',    '+61 2 9000 5678', '2 Macquarie St, Sydney NSW 2000',  NULL,                                  'LEAD',     1, 0, NOW(6), NOW(6)),
  (3, 1, 'Peter Ng',    'Bondi Traders',       'peter@traders.test', '+61 400 111 222', '10 Campbell Pde, Bondi NSW 2026',  'Annual tax return client.',           'INACTIVE', 2, 0, NOW(6), NOW(6)),
  (4, 2, 'Sarah Brown', 'Brown Family Trust',  'sarah@brown.test',   '+61 400 333 444', '5 Hall St, Bondi NSW 2026',        'Estate planning matter.',             'ACTIVE',   3, 0, NOW(6), NOW(6));

INSERT INTO client_tags (client_id, tag) VALUES
  (1, 'vip'), (1, 'tax'), (2, 'prospect'), (3, 'tax'), (4, 'estate');

INSERT INTO client_notes (firm_id, client_id, author_id, body, created_at) VALUES
  (1, 1, 1, 'Called about BAS lodgement. Sending forms tomorrow.', NOW(6) - INTERVAL 2 DAY),
  (1, 1, 2, 'Forms sent by email.',                                 NOW(6) - INTERVAL 1 DAY),
  (2, 4, 3, 'First meeting booked for next week.',                  NOW(6));

INSERT INTO audit_logs (firm_id, actor_user_id, actor_name, actor_email, action, entity_type, entity_id, entity_label, changes, created_at) VALUES
  (1, 1, 'Alice Admin',   'admin@harbour.test',  'CLIENT_CREATED', 'CLIENT', 1, 'John Smith',  NULL, NOW(6)),
  (1, 1, 'Alice Admin',   'admin@harbour.test',  'CLIENT_CREATED', 'CLIENT', 2, 'Mary Wong',   NULL, NOW(6)),
  (1, 2, 'Mia Member',    'member@harbour.test', 'CLIENT_CREATED', 'CLIENT', 3, 'Peter Ng',    NULL, NOW(6)),
  (2, 3, 'Ben Barrister', 'admin@bondi.test',    'CLIENT_CREATED', 'CLIENT', 4, 'Sarah Brown', NULL, NOW(6));
