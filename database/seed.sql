-- =====================================================================
-- Client Manager: demo data (optional)
-- =====================================================================
-- Import AFTER the tables exist (after schema.sql, or after the backend has
-- started once). Only for local development and demos: never in production.
--
-- Demo logins (password for all: Password123)
--   Firm "Harbour Accounting":  admin@harbour.test (Admin), member@harbour.test (Member)
--                               client@harbour.test (Client portal, linked to client John Smith)
--   Firm "Bondi Legal":         admin@bondi.test   (Admin)
--                               client@bondi.test  (Client portal, linked to client Sarah Brown)
-- Use the two firms to see tenant isolation: Bondi users cannot see Harbour clients.
-- Sign in as a client portal login to see only that client's cases and progress.
--
-- Already have the older demo data? This file expects an empty database. In phpMyAdmin,
-- drop the "clientapp" database, start the backend once (it recreates the tables), then
-- import this file again.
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

-- Peter Ng is archived (hidden from the default client list; see the "Archived" tab).
INSERT INTO clients (id, firm_id, name, company, email, phone, address, notes, status, created_by, version, created_at, updated_at, archived_at) VALUES
  (1, 1, 'John Smith',  'Smith & Co Pty Ltd',  'john@smithco.test',  '+61 2 9000 1234', '1 George St, Sydney NSW 2000',     'Prefers phone calls in the morning.', 'ACTIVE',   1, 0, NOW(6), NOW(6), NULL),
  (2, 1, 'Mary Wong',   'Opera House Ltd',     'mary@opera.test',    '+61 2 9000 5678', '2 Macquarie St, Sydney NSW 2000',  NULL,                                  'LEAD',     1, 0, NOW(6), NOW(6), NULL),
  (3, 1, 'Peter Ng',    'Bondi Traders',       'peter@traders.test', '+61 400 111 222', '10 Campbell Pde, Bondi NSW 2026',  'Annual tax return client.',           'INACTIVE', 2, 0, NOW(6), NOW(6), NOW(6) - INTERVAL 3 DAY),
  (4, 2, 'Sarah Brown', 'Brown Family Trust',  'sarah@brown.test',   '+61 400 333 444', '5 Hall St, Bondi NSW 2026',        'Estate planning matter.',             'ACTIVE',   3, 0, NOW(6), NOW(6), NULL);

-- Client portal logins (role CLIENT). They are linked to one client and can only see its cases.
INSERT INTO users (id, firm_id, email, password_hash, full_name, role, enabled, failed_login_count, created_at, updated_at, client_id) VALUES
  (4, 1, 'client@harbour.test', '$2a$12$hyzwaXHpjtY5YFqOCbcGM.dsU6qQBSQQl4ZlFv1kKV5jW52XMWPRu', 'John Smith',  'CLIENT', TRUE, 0, NOW(6), NOW(6), 1),
  (5, 2, 'client@bondi.test',   '$2a$12$hyzwaXHpjtY5YFqOCbcGM.dsU6qQBSQQl4ZlFv1kKV5jW52XMWPRu', 'Sarah Brown', 'CLIENT', TRUE, 0, NOW(6), NOW(6), 4);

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
INSERT INTO audit_logs (firm_id, actor_user_id, actor_name, actor_email, action, entity_type, entity_id, entity_label, changes, created_at) VALUES
  (1, 2, 'Mia Member',    'member@harbour.test', 'CLIENT_ARCHIVED', 'CLIENT', 3, 'Peter Ng', NULL, NOW(6) - INTERVAL 3 DAY);

-- ---------------------------------------------------------------------
-- Case types (each firm has its own list; Admins manage them)
-- ---------------------------------------------------------------------
INSERT INTO case_types (id, firm_id, name, description, active, created_at, updated_at) VALUES
  (1, 1, 'Tax return',        'Individual or company income tax return.',     TRUE,  NOW(6), NOW(6)),
  (2, 1, 'BAS lodgement',     'Quarterly Business Activity Statement.',       TRUE,  NOW(6), NOW(6)),
  (3, 1, 'Business advisory', 'Structure, cash flow and growth advice.',      TRUE,  NOW(6), NOW(6)),
  (4, 1, 'Payroll setup',     'No longer offered (kept for old cases).',      FALSE, NOW(6), NOW(6)),
  (5, 2, 'Estate planning',   'Wills, trusts and powers of attorney.',        TRUE,  NOW(6), NOW(6)),
  (6, 2, 'Contract review',   'Review and advice on contracts and leases.',   TRUE,  NOW(6), NOW(6)),
  (7, 2, 'Litigation',        'Disputes that may go to court.',               TRUE,  NOW(6), NOW(6)),
  (8, 2, 'Conveyancing',      'Buying or selling property.',                  TRUE,  NOW(6), NOW(6));

-- ---------------------------------------------------------------------
-- Cases. reference is the unique case id shown to people (unique per firm).
-- Statuses: OPEN -> IN_PROGRESS -> AWAITING_CLIENT -> COMPLETED
-- ---------------------------------------------------------------------
INSERT INTO cases (id, firm_id, reference, client_id, case_type_id, title, description, status, assigned_to, due_date, archived_at, archived_with_client, created_by, version, created_at, updated_at) VALUES
  (1, 1, 'CASE-2026-0001', 1, 1, '2025-26 individual tax return', 'Prepare and lodge the 2025-26 return. Waiting on rental property statements.', 'IN_PROGRESS',     2,    CURRENT_DATE + INTERVAL 30 DAY, NULL, FALSE, 1, 1, NOW(6) - INTERVAL 20 DAY, NOW(6) - INTERVAL 2 DAY),
  (2, 1, 'CASE-2026-0002', 1, 2, 'Q2 BAS lodgement',              'Quarter 2 BAS for Smith & Co Pty Ltd.',                                       'AWAITING_CLIENT', 1,    CURRENT_DATE + INTERVAL 10 DAY, NULL, FALSE, 1, 1, NOW(6) - INTERVAL 15 DAY, NOW(6) - INTERVAL 1 DAY),
  (3, 1, 'CASE-2026-0003', 2, 3, 'Business structure review',     'Compare sole trader vs company for the new venture.',                         'OPEN',            NULL, NULL,                           NULL, FALSE, 2, 0, NOW(6) - INTERVAL 5 DAY,  NOW(6) - INTERVAL 5 DAY),
  (4, 1, 'CASE-2026-0004', 1, 4, 'Payroll system setup',          'Set up payroll for two new staff.',                                           'COMPLETED',       2,    NULL,                           NOW(6) - INTERVAL 7 DAY, FALSE, 1, 2, NOW(6) - INTERVAL 60 DAY, NOW(6) - INTERVAL 7 DAY),
  (5, 1, 'CASE-2026-0005', 3, 1, 'Annual company tax return',     'Bondi Traders company return.',                                               'IN_PROGRESS',     2,    NULL,                           NOW(6) - INTERVAL 3 DAY, TRUE,  2, 1, NOW(6) - INTERVAL 40 DAY, NOW(6) - INTERVAL 3 DAY),
  (6, 2, 'CASE-2026-0001', 4, 5, 'Brown Family Trust estate plan', 'Update the trust deed and both wills.',                                       'IN_PROGRESS',     3,    CURRENT_DATE + INTERVAL 21 DAY, NULL, FALSE, 3, 1, NOW(6) - INTERVAL 12 DAY, NOW(6) - INTERVAL 1 DAY),
  (7, 2, 'CASE-2026-0002', 4, 6, 'Shop lease review',             'Review the new 5-year retail lease before signing.',                          'OPEN',            NULL, CURRENT_DATE + INTERVAL 7 DAY,  NULL, FALSE, 3, 0, NOW(6) - INTERVAL 2 DAY,  NOW(6) - INTERVAL 2 DAY);

-- The next case reference each firm will hand out (per year).
INSERT INTO case_reference_counters (firm_id, ref_year, last_number) VALUES
  (1, 2026, 5),
  (2, 2026, 2);

-- Case history. visible_to_client = TRUE entries also show in the client portal.
INSERT INTO case_events (firm_id, case_id, actor_user_id, actor_name, event_type, details, visible_to_client, created_at) VALUES
  (1, 1, 1, 'Alice Admin', 'CREATED',        'Case opened: Tax return (Open)',                                  TRUE,  NOW(6) - INTERVAL 20 DAY),
  (1, 1, 1, 'Alice Admin', 'ASSIGNED',       'Assigned to Mia Member',                                          FALSE, NOW(6) - INTERVAL 20 DAY),
  (1, 1, 2, 'Mia Member',  'STATUS_CHANGED', 'Status changed from Open to In progress',                         TRUE,  NOW(6) - INTERVAL 10 DAY),
  (1, 1, 2, 'Mia Member',  'NOTE',           'We have your income statement. Please send the rental property statements when you can.', TRUE, NOW(6) - INTERVAL 9 DAY),
  (1, 1, 2, 'Mia Member',  'NOTE',           'Internal: check depreciation schedule from last year.',           FALSE, NOW(6) - INTERVAL 2 DAY),
  (1, 2, 1, 'Alice Admin', 'CREATED',        'Case opened: BAS lodgement (Open)',                               TRUE,  NOW(6) - INTERVAL 15 DAY),
  (1, 2, 1, 'Alice Admin', 'ASSIGNED',       'Assigned to Alice Admin',                                         FALSE, NOW(6) - INTERVAL 15 DAY),
  (1, 2, 1, 'Alice Admin', 'STATUS_CHANGED', 'Status changed from Open to Awaiting client',                     TRUE,  NOW(6) - INTERVAL 1 DAY),
  (1, 2, 1, 'Alice Admin', 'NOTE',           'Please upload your sales invoices for April to June.',            TRUE,  NOW(6) - INTERVAL 1 DAY),
  (1, 3, 2, 'Mia Member',  'CREATED',        'Case opened: Business advisory (Open)',                           TRUE,  NOW(6) - INTERVAL 5 DAY),
  (1, 4, 1, 'Alice Admin', 'CREATED',        'Case opened: Payroll setup (Open)',                               TRUE,  NOW(6) - INTERVAL 60 DAY),
  (1, 4, 2, 'Mia Member',  'STATUS_CHANGED', 'Status changed from Open to Completed',                           TRUE,  NOW(6) - INTERVAL 30 DAY),
  (1, 4, 1, 'Alice Admin', 'ARCHIVED',       'Case archived',                                                   FALSE, NOW(6) - INTERVAL 7 DAY),
  (1, 5, 2, 'Mia Member',  'CREATED',        'Case opened: Tax return (In progress)',                           TRUE,  NOW(6) - INTERVAL 40 DAY),
  (1, 5, 2, 'Mia Member',  'ARCHIVED',       'Archived because the client Peter Ng was archived',               FALSE, NOW(6) - INTERVAL 3 DAY),
  (2, 6, 3, 'Ben Barrister', 'CREATED',        'Case opened: Estate planning (Open)',                           TRUE,  NOW(6) - INTERVAL 12 DAY),
  (2, 6, 3, 'Ben Barrister', 'ASSIGNED',       'Assigned to Ben Barrister',                                     FALSE, NOW(6) - INTERVAL 12 DAY),
  (2, 6, 3, 'Ben Barrister', 'STATUS_CHANGED', 'Status changed from Open to In progress',                       TRUE,  NOW(6) - INTERVAL 1 DAY),
  (2, 7, 3, 'Ben Barrister', 'CREATED',        'Case opened: Contract review (Open)',                           TRUE,  NOW(6) - INTERVAL 2 DAY);

INSERT INTO audit_logs (firm_id, actor_user_id, actor_name, actor_email, action, entity_type, entity_id, entity_label, changes, created_at) VALUES
  (1, 1, 'Alice Admin',   'admin@harbour.test',  'CASE_CREATED',  'CASE', 1, 'CASE-2026-0001 2025-26 individual tax return', NULL, NOW(6) - INTERVAL 20 DAY),
  (1, 1, 'Alice Admin',   'admin@harbour.test',  'CASE_CREATED',  'CASE', 2, 'CASE-2026-0002 Q2 BAS lodgement',              NULL, NOW(6) - INTERVAL 15 DAY),
  (1, 2, 'Mia Member',    'member@harbour.test', 'CASE_CREATED',  'CASE', 3, 'CASE-2026-0003 Business structure review',     NULL, NOW(6) - INTERVAL 5 DAY),
  (1, 1, 'Alice Admin',   'admin@harbour.test',  'CASE_CREATED',  'CASE', 4, 'CASE-2026-0004 Payroll system setup',          NULL, NOW(6) - INTERVAL 60 DAY),
  (1, 1, 'Alice Admin',   'admin@harbour.test',  'CASE_ARCHIVED', 'CASE', 4, 'CASE-2026-0004 Payroll system setup',          NULL, NOW(6) - INTERVAL 7 DAY),
  (1, 2, 'Mia Member',    'member@harbour.test', 'CASE_CREATED',  'CASE', 5, 'CASE-2026-0005 Annual company tax return',     NULL, NOW(6) - INTERVAL 40 DAY),
  (1, 2, 'Mia Member',    'member@harbour.test', 'CASE_ARCHIVED', 'CASE', 5, 'CASE-2026-0005 Annual company tax return',     NULL, NOW(6) - INTERVAL 3 DAY),
  (2, 3, 'Ben Barrister', 'admin@bondi.test',    'CASE_CREATED',  'CASE', 6, 'CASE-2026-0001 Brown Family Trust estate plan', NULL, NOW(6) - INTERVAL 12 DAY),
  (2, 3, 'Ben Barrister', 'admin@bondi.test',    'CASE_CREATED',  'CASE', 7, 'CASE-2026-0002 Shop lease review',             NULL, NOW(6) - INTERVAL 2 DAY);
