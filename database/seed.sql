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
--   Firm "Ishtique Legals":     admin@ishtique.test (Admin), member@ishtique.test (Member)
--                               client@ishtique.test (Client portal, linked to client Rafi Chowdhury)
-- Use the firms to see tenant isolation: Bondi users cannot see Harbour clients.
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
-- Extra Harbour clients spread over the last 8 weeks, so the dashboard
-- (status chart, "new clients per week", latest notes) has something to show.
-- ---------------------------------------------------------------------
INSERT INTO clients (id, firm_id, name, company, email, phone, address, notes, status, created_by, version, created_at, updated_at) VALUES
  (5,  1, 'Olivia Chen',     'Chen Dental Group',     'olivia@chendental.test', '+61 2 9000 2001', '12 Pitt St, Sydney NSW 2000',      NULL, 'ACTIVE',   1, 0, NOW(6) - INTERVAL 52 DAY, NOW(6) - INTERVAL 3 DAY),
  (6,  1, 'Liam Patel',      'Patel Imports',         'liam@patelimports.test', '+61 400 200 002', '8 King St, Newtown NSW 2042',      NULL, 'LEAD',     2, 0, NOW(6) - INTERVAL 45 DAY, NOW(6) - INTERVAL 10 DAY),
  (7,  1, 'Grace Kim',       'Kim Architecture',      'grace@kimarch.test',     '+61 2 9000 2003', '40 Crown St, Surry Hills NSW 2010', NULL, 'ACTIVE',   1, 0, NOW(6) - INTERVAL 38 DAY, NOW(6) - INTERVAL 1 DAY),
  (8,  1, 'Noah Williams',   'Williams Plumbing',     'noah@wplumb.test',       '+61 400 200 004', '3 Bay Rd, Waverton NSW 2060',      NULL, 'INACTIVE', 2, 0, NOW(6) - INTERVAL 31 DAY, NOW(6) - INTERVAL 20 DAY),
  (9,  1, 'Ava Thompson',    'Thompson Cafe',         'ava@tcafe.test',         '+61 400 200 005', '77 Darling St, Balmain NSW 2041',  NULL, 'ACTIVE',   1, 0, NOW(6) - INTERVAL 24 DAY, NOW(6) - INTERVAL 2 DAY),
  (10, 1, 'Ethan Nguyen',    'Nguyen Logistics',      'ethan@nlog.test',        '+61 2 9000 2006', '15 Wharf Rd, Pyrmont NSW 2009',    NULL, 'LEAD',     2, 0, NOW(6) - INTERVAL 17 DAY, NOW(6) - INTERVAL 5 DAY),
  (11, 1, 'Chloe Martin',    'Martin & Daughters',    'chloe@martind.test',     '+61 400 200 007', '9 Oxford St, Paddington NSW 2021', NULL, 'ACTIVE',   1, 0, NOW(6) - INTERVAL 12 DAY, NOW(6) - INTERVAL 12 DAY),
  (12, 1, 'Lucas Rossi',     'Rossi Ristorante',      'lucas@rossi.test',       '+61 2 9000 2008', '21 Norton St, Leichhardt NSW 2040', NULL, 'LEAD',    1, 0, NOW(6) - INTERVAL 9 DAY,  NOW(6) - INTERVAL 4 HOUR),
  (13, 1, 'Isla Murphy',     'Murphy Physio',         'isla@mphysio.test',      '+61 400 200 009', '6 Military Rd, Neutral Bay NSW 2089', NULL, 'ACTIVE', 2, 0, NOW(6) - INTERVAL 4 DAY,  NOW(6) - INTERVAL 1 HOUR),
  (14, 1, 'Jack Wilson',     'Wilson Electrical',     'jack@welec.test',        '+61 400 200 010', '50 Parramatta Rd, Annandale NSW 2038', NULL, 'LEAD',  1, 0, NOW(6) - INTERVAL 1 DAY,  NOW(6) - INTERVAL 1 DAY);

INSERT INTO client_tags (client_id, tag) VALUES
  (5, 'vip'), (5, 'payroll'), (6, 'prospect'), (6, 'import'), (7, 'tax'), (7, 'payroll'),
  (8, 'tax'), (9, 'bas'), (9, 'tax'), (10, 'prospect'), (11, 'vip'), (11, 'tax'),
  (12, 'prospect'), (12, 'bas'), (13, 'payroll'), (14, 'prospect');

INSERT INTO client_notes (firm_id, client_id, author_id, body, created_at) VALUES
  (1, 7,  1, 'Quarterly BAS reviewed and lodged.',                    NOW(6) - INTERVAL 1 DAY),
  (1, 12, 2, 'Intro call went well. Sending engagement letter.',      NOW(6) - INTERVAL 4 HOUR),
  (1, 13, 1, 'New payroll setup for 6 staff, starting next month.',   NOW(6) - INTERVAL 1 HOUR);

INSERT INTO audit_logs (firm_id, actor_user_id, actor_name, actor_email, action, entity_type, entity_id, entity_label, changes, created_at) VALUES
  (1, 1, 'Alice Admin', 'admin@harbour.test',  'CLIENT_CREATED', 'CLIENT', 5,  'Olivia Chen',   NULL, NOW(6) - INTERVAL 52 DAY),
  (1, 2, 'Mia Member',  'member@harbour.test', 'CLIENT_CREATED', 'CLIENT', 6,  'Liam Patel',    NULL, NOW(6) - INTERVAL 45 DAY),
  (1, 1, 'Alice Admin', 'admin@harbour.test',  'CLIENT_CREATED', 'CLIENT', 7,  'Grace Kim',     NULL, NOW(6) - INTERVAL 38 DAY),
  (1, 2, 'Mia Member',  'member@harbour.test', 'CLIENT_CREATED', 'CLIENT', 8,  'Noah Williams', NULL, NOW(6) - INTERVAL 31 DAY),
  (1, 1, 'Alice Admin', 'admin@harbour.test',  'CLIENT_CREATED', 'CLIENT', 9,  'Ava Thompson',  NULL, NOW(6) - INTERVAL 24 DAY),
  (1, 2, 'Mia Member',  'member@harbour.test', 'CLIENT_CREATED', 'CLIENT', 10, 'Ethan Nguyen',  NULL, NOW(6) - INTERVAL 17 DAY),
  (1, 1, 'Alice Admin', 'admin@harbour.test',  'CLIENT_CREATED', 'CLIENT', 11, 'Chloe Martin',  NULL, NOW(6) - INTERVAL 12 DAY),
  (1, 1, 'Alice Admin', 'admin@harbour.test',  'CLIENT_CREATED', 'CLIENT', 12, 'Lucas Rossi',   NULL, NOW(6) - INTERVAL 9 DAY),
  (1, 2, 'Mia Member',  'member@harbour.test', 'CLIENT_CREATED', 'CLIENT', 13, 'Isla Murphy',   NULL, NOW(6) - INTERVAL 4 DAY),
  (1, 1, 'Alice Admin', 'admin@harbour.test',  'CLIENT_CREATED', 'CLIENT', 14, 'Jack Wilson',   NULL, NOW(6) - INTERVAL 1 DAY);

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

-- ---------------------------------------------------------------------
-- Third firm: Ishtique Legals (same content as seed-ishtique-legals.sql;
-- change both files together)
-- ---------------------------------------------------------------------
START TRANSACTION;

INSERT INTO firms (name, created_at) VALUES ('Ishtique Legals', UTC_TIMESTAMP(6) - INTERVAL 60 DAY);
SET @firm = (SELECT MAX(id) FROM firms WHERE name = 'Ishtique Legals');

-- Staff logins. BCrypt (cost 12) hash of "Password123"
SET @pw = '$2a$12$hyzwaXHpjtY5YFqOCbcGM.dsU6qQBSQQl4ZlFv1kKV5jW52XMWPRu';
INSERT INTO users (firm_id, email, password_hash, full_name, role, enabled, failed_login_count, created_at, updated_at) VALUES
  (@firm, 'admin@ishtique.test',  @pw, 'Ishtique Ahmed', 'ADMIN',  TRUE, 0, UTC_TIMESTAMP(6) - INTERVAL 60 DAY, UTC_TIMESTAMP(6) - INTERVAL 60 DAY),
  (@firm, 'member@ishtique.test', @pw, 'Farah Karim',    'MEMBER', TRUE, 0, UTC_TIMESTAMP(6) - INTERVAL 58 DAY, UTC_TIMESTAMP(6) - INTERVAL 58 DAY);
SET @admin  = (SELECT id FROM users WHERE email = 'admin@ishtique.test');
SET @member = (SELECT id FROM users WHERE email = 'member@ishtique.test');

-- Clients. Kamal Uddin is archived (see the "Archived" tab).
INSERT INTO clients (firm_id, name, company, email, phone, address, notes, status, created_by, version, created_at, updated_at, archived_at) VALUES
  (@firm, 'Rafi Chowdhury', 'Chowdhury Textiles Ltd', 'client@ishtique.test',   '+880 1000 000 101', '12 Gulshan Avenue, Dhaka 1212',  'Prefers email. Main contact for the company.', 'ACTIVE',   @admin,  0, UTC_TIMESTAMP(6) - INTERVAL 50 DAY, UTC_TIMESTAMP(6) - INTERVAL 1 DAY,  NULL),
  (@firm, 'Sadia Rahman',   NULL,                     'sadia@rahman.test',      '+880 1000 000 102', '45 Dhanmondi Road 8, Dhaka 1205', 'Buying her first apartment.',                  'ACTIVE',   @member, 0, UTC_TIMESTAMP(6) - INTERVAL 32 DAY, UTC_TIMESTAMP(6) - INTERVAL 3 DAY,  NULL),
  (@firm, 'Imran Hossain',  'Hossain Foods',          'imran@hossainfoods.test', '+880 1000 000 103', '7 Agrabad C/A, Chattogram 4100', 'Asked for a quote on supplier contracts.',      'LEAD',     @member, 0, UTC_TIMESTAMP(6) - INTERVAL 6 DAY,  UTC_TIMESTAMP(6) - INTERVAL 5 DAY,  NULL),
  (@firm, 'Nadia Sultana',  'Sultana Design Studio',  'nadia@sultana.test',     '+880 1000 000 104', '23 Banani Road 11, Dhaka 1213',   NULL,                                           'ACTIVE',   @admin,  0, UTC_TIMESTAMP(6) - INTERVAL 18 DAY, UTC_TIMESTAMP(6) - INTERVAL 4 DAY,  NULL),
  (@firm, 'Kamal Uddin',    'Uddin Transport',        'kamal@uddin.test',       '+880 1000 000 105', '3 Station Road, Sylhet 3100',     'Matter finished. Kept for the record.',        'INACTIVE', @admin,  0, UTC_TIMESTAMP(6) - INTERVAL 55 DAY, UTC_TIMESTAMP(6) - INTERVAL 10 DAY, UTC_TIMESTAMP(6) - INTERVAL 10 DAY);
SET @rafi  = (SELECT id FROM clients WHERE firm_id = @firm AND name = 'Rafi Chowdhury');
SET @sadia = (SELECT id FROM clients WHERE firm_id = @firm AND name = 'Sadia Rahman');
SET @imran = (SELECT id FROM clients WHERE firm_id = @firm AND name = 'Imran Hossain');
SET @nadia = (SELECT id FROM clients WHERE firm_id = @firm AND name = 'Nadia Sultana');
SET @kamal = (SELECT id FROM clients WHERE firm_id = @firm AND name = 'Kamal Uddin');

-- Client portal login, linked to Rafi Chowdhury. It can only see the cases of that client.
INSERT INTO users (firm_id, email, password_hash, full_name, role, enabled, failed_login_count, created_at, updated_at, client_id) VALUES
  (@firm, 'client@ishtique.test', @pw, 'Rafi Chowdhury', 'CLIENT', TRUE, 0, UTC_TIMESTAMP(6) - INTERVAL 49 DAY, UTC_TIMESTAMP(6) - INTERVAL 49 DAY, @rafi);

INSERT INTO client_tags (client_id, tag) VALUES
  (@rafi, 'vip'), (@rafi, 'corporate'), (@sadia, 'property'), (@imran, 'prospect'), (@nadia, 'contracts'), (@kamal, 'closed');

INSERT INTO client_notes (firm_id, client_id, author_id, body, created_at) VALUES
  (@firm, @rafi,  @admin,  'Met at the office. Agreed on the plan for the payment dispute.', UTC_TIMESTAMP(6) - INTERVAL 14 DAY),
  (@firm, @rafi,  @member, 'Asked for copies of the unpaid invoices.',                       UTC_TIMESTAMP(6) - INTERVAL 1 DAY),
  (@firm, @sadia, @member, 'Seller sent the title deed for checking.',                       UTC_TIMESTAMP(6) - INTERVAL 3 DAY),
  (@firm, @imran, @member, 'First phone call. Sending a fee quote.',                         UTC_TIMESTAMP(6) - INTERVAL 5 DAY);

INSERT INTO case_types (firm_id, name, description, active, created_at, updated_at) VALUES
  (@firm, 'Civil litigation',  'Disputes that may go to court.',               TRUE,  UTC_TIMESTAMP(6) - INTERVAL 60 DAY, UTC_TIMESTAMP(6) - INTERVAL 60 DAY),
  (@firm, 'Contract review',   'Checking and advising on contracts.',          TRUE,  UTC_TIMESTAMP(6) - INTERVAL 60 DAY, UTC_TIMESTAMP(6) - INTERVAL 60 DAY),
  (@firm, 'Property transfer', 'Buying, selling or transferring property.',    TRUE,  UTC_TIMESTAMP(6) - INTERVAL 60 DAY, UTC_TIMESTAMP(6) - INTERVAL 60 DAY),
  (@firm, 'Company formation', 'Registering a new company and its documents.', TRUE,  UTC_TIMESTAMP(6) - INTERVAL 60 DAY, UTC_TIMESTAMP(6) - INTERVAL 60 DAY);
SET @litigation = (SELECT id FROM case_types WHERE firm_id = @firm AND name = 'Civil litigation');
SET @contract   = (SELECT id FROM case_types WHERE firm_id = @firm AND name = 'Contract review');
SET @property   = (SELECT id FROM case_types WHERE firm_id = @firm AND name = 'Property transfer');
SET @company    = (SELECT id FROM case_types WHERE firm_id = @firm AND name = 'Company formation');

-- Case numbers start at 0001 again because each firm has its own numbering.
INSERT INTO cases (firm_id, reference, client_id, case_type_id, title, description, status, assigned_to, due_date, archived_at, archived_with_client, created_by, version, created_at, updated_at) VALUES
  (@firm, 'CASE-2026-0001', @kamal, @contract,   'Vehicle lease agreement check',    'Review of the lease for three delivery trucks.',               'COMPLETED',       @member, NULL,                            UTC_TIMESTAMP(6) - INTERVAL 10 DAY, TRUE,  @admin,  2, UTC_TIMESTAMP(6) - INTERVAL 54 DAY, UTC_TIMESTAMP(6) - INTERVAL 10 DAY),
  (@firm, 'CASE-2026-0002', @rafi,  @company,    'Register Chowdhury Exports Ltd',   'Name clearance, company documents and registration.',          'COMPLETED',       @member, NULL,                            NULL,                               FALSE, @admin,  2, UTC_TIMESTAMP(6) - INTERVAL 48 DAY, UTC_TIMESTAMP(6) - INTERVAL 20 DAY),
  (@firm, 'CASE-2026-0003', @sadia, @property,   'Dhanmondi apartment purchase',     'Check the title deed and prepare the sale agreement.',         'IN_PROGRESS',     @member, CURRENT_DATE + INTERVAL 25 DAY,  NULL,                               FALSE, @member, 1, UTC_TIMESTAMP(6) - INTERVAL 30 DAY, UTC_TIMESTAMP(6) - INTERVAL 3 DAY),
  (@firm, 'CASE-2026-0004', @rafi,  @litigation, 'Unpaid invoices from a buyer',     'Recover payment for two late textile orders.',                 'IN_PROGRESS',     @admin,  CURRENT_DATE + INTERVAL 14 DAY,  NULL,                               FALSE, @admin,  1, UTC_TIMESTAMP(6) - INTERVAL 15 DAY, UTC_TIMESTAMP(6) - INTERVAL 2 DAY),
  (@firm, 'CASE-2026-0005', @nadia, @contract,   'Design service contract template', 'Write a standard contract for new design customers.',          'OPEN',            NULL,    NULL,                            NULL,                               FALSE, @admin,  0, UTC_TIMESTAMP(6) - INTERVAL 4 DAY,  UTC_TIMESTAMP(6) - INTERVAL 4 DAY),
  (@firm, 'CASE-2026-0006', @rafi,  @contract,   'Factory rent agreement review',    'Review the new 3-year factory rent agreement before signing.', 'AWAITING_CLIENT', @member, CURRENT_DATE + INTERVAL 7 DAY,   NULL,                               FALSE, @member, 1, UTC_TIMESTAMP(6) - INTERVAL 3 DAY,  UTC_TIMESTAMP(6) - INTERVAL 1 DAY);
SET @c1 = (SELECT id FROM cases WHERE firm_id = @firm AND reference = 'CASE-2026-0001');
SET @c2 = (SELECT id FROM cases WHERE firm_id = @firm AND reference = 'CASE-2026-0002');
SET @c3 = (SELECT id FROM cases WHERE firm_id = @firm AND reference = 'CASE-2026-0003');
SET @c4 = (SELECT id FROM cases WHERE firm_id = @firm AND reference = 'CASE-2026-0004');
SET @c5 = (SELECT id FROM cases WHERE firm_id = @firm AND reference = 'CASE-2026-0005');
SET @c6 = (SELECT id FROM cases WHERE firm_id = @firm AND reference = 'CASE-2026-0006');

-- The app continues from the last number used, so the next case is CASE-2026-0007.
INSERT INTO case_reference_counters (firm_id, ref_year, last_number) VALUES (@firm, 2026, 6);

-- Case history. visible_to_client = TRUE entries also show in the client portal.
INSERT INTO case_events (firm_id, case_id, actor_user_id, actor_name, event_type, details, visible_to_client, created_at) VALUES
  (@firm, @c1, @admin,  'Ishtique Ahmed', 'CREATED',        'Case opened: Contract review (Open)',                       TRUE,  UTC_TIMESTAMP(6) - INTERVAL 54 DAY),
  (@firm, @c1, @admin,  'Ishtique Ahmed', 'ASSIGNED',       'Assigned to Farah Karim',                                   FALSE, UTC_TIMESTAMP(6) - INTERVAL 54 DAY),
  (@firm, @c1, @member, 'Farah Karim',    'STATUS_CHANGED', 'Status changed from Open to Completed',                     TRUE,  UTC_TIMESTAMP(6) - INTERVAL 40 DAY),
  (@firm, @c1, @admin,  'Ishtique Ahmed', 'ARCHIVED',       'Archived because the client Kamal Uddin was archived',      FALSE, UTC_TIMESTAMP(6) - INTERVAL 10 DAY),
  (@firm, @c2, @admin,  'Ishtique Ahmed', 'CREATED',        'Case opened: Company formation (Open)',                     TRUE,  UTC_TIMESTAMP(6) - INTERVAL 48 DAY),
  (@firm, @c2, @admin,  'Ishtique Ahmed', 'ASSIGNED',       'Assigned to Farah Karim',                                   FALSE, UTC_TIMESTAMP(6) - INTERVAL 48 DAY),
  (@firm, @c2, @member, 'Farah Karim',    'STATUS_CHANGED', 'Status changed from Open to In progress',                   TRUE,  UTC_TIMESTAMP(6) - INTERVAL 40 DAY),
  (@firm, @c2, @member, 'Farah Karim',    'NOTE',           'Your company is registered. The certificate is ready to collect.', TRUE, UTC_TIMESTAMP(6) - INTERVAL 21 DAY),
  (@firm, @c2, @member, 'Farah Karim',    'STATUS_CHANGED', 'Status changed from In progress to Completed',              TRUE,  UTC_TIMESTAMP(6) - INTERVAL 20 DAY),
  (@firm, @c3, @member, 'Farah Karim',    'CREATED',        'Case opened: Property transfer (Open)',                     TRUE,  UTC_TIMESTAMP(6) - INTERVAL 30 DAY),
  (@firm, @c3, @member, 'Farah Karim',    'ASSIGNED',       'Assigned to Farah Karim',                                   FALSE, UTC_TIMESTAMP(6) - INTERVAL 30 DAY),
  (@firm, @c3, @member, 'Farah Karim',    'STATUS_CHANGED', 'Status changed from Open to In progress',                   TRUE,  UTC_TIMESTAMP(6) - INTERVAL 3 DAY),
  (@firm, @c4, @admin,  'Ishtique Ahmed', 'CREATED',        'Case opened: Civil litigation (Open)',                      TRUE,  UTC_TIMESTAMP(6) - INTERVAL 15 DAY),
  (@firm, @c4, @admin,  'Ishtique Ahmed', 'ASSIGNED',       'Assigned to Ishtique Ahmed',                                FALSE, UTC_TIMESTAMP(6) - INTERVAL 15 DAY),
  (@firm, @c4, @admin,  'Ishtique Ahmed', 'STATUS_CHANGED', 'Status changed from Open to In progress',                   TRUE,  UTC_TIMESTAMP(6) - INTERVAL 9 DAY),
  (@firm, @c4, @admin,  'Ishtique Ahmed', 'NOTE',           'We sent a legal notice to the buyer. They have 14 days to reply.', TRUE, UTC_TIMESTAMP(6) - INTERVAL 8 DAY),
  (@firm, @c4, @admin,  'Ishtique Ahmed', 'NOTE',           'Internal: prepare the court papers in case there is no reply.', FALSE, UTC_TIMESTAMP(6) - INTERVAL 2 DAY),
  (@firm, @c5, @admin,  'Ishtique Ahmed', 'CREATED',        'Case opened: Contract review (Open)',                       TRUE,  UTC_TIMESTAMP(6) - INTERVAL 4 DAY),
  (@firm, @c6, @member, 'Farah Karim',    'CREATED',        'Case opened: Contract review (Open)',                       TRUE,  UTC_TIMESTAMP(6) - INTERVAL 3 DAY),
  (@firm, @c6, @member, 'Farah Karim',    'ASSIGNED',       'Assigned to Farah Karim',                                   FALSE, UTC_TIMESTAMP(6) - INTERVAL 3 DAY),
  (@firm, @c6, @member, 'Farah Karim',    'STATUS_CHANGED', 'Status changed from Open to Awaiting client',               TRUE,  UTC_TIMESTAMP(6) - INTERVAL 1 DAY),
  (@firm, @c6, @member, 'Farah Karim',    'NOTE',           'Please send us the signed copy of the old rent agreement.', TRUE,  UTC_TIMESTAMP(6) - INTERVAL 1 DAY);

INSERT INTO audit_logs (firm_id, actor_user_id, actor_name, actor_email, action, entity_type, entity_id, entity_label, changes, created_at) VALUES
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CLIENT_CREATED',  'CLIENT', @kamal, 'Kamal Uddin',    NULL, UTC_TIMESTAMP(6) - INTERVAL 55 DAY),
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CASE_CREATED',    'CASE',   @c1, 'CASE-2026-0001 Vehicle lease agreement check',    NULL, UTC_TIMESTAMP(6) - INTERVAL 54 DAY),
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CLIENT_CREATED',  'CLIENT', @rafi,  'Rafi Chowdhury', NULL, UTC_TIMESTAMP(6) - INTERVAL 50 DAY),
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CASE_CREATED',    'CASE',   @c2, 'CASE-2026-0002 Register Chowdhury Exports Ltd',   NULL, UTC_TIMESTAMP(6) - INTERVAL 48 DAY),
  (@firm, @member, 'Farah Karim',    'member@ishtique.test', 'CLIENT_CREATED',  'CLIENT', @sadia, 'Sadia Rahman',   NULL, UTC_TIMESTAMP(6) - INTERVAL 32 DAY),
  (@firm, @member, 'Farah Karim',    'member@ishtique.test', 'CASE_CREATED',    'CASE',   @c3, 'CASE-2026-0003 Dhanmondi apartment purchase',     NULL, UTC_TIMESTAMP(6) - INTERVAL 30 DAY),
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CLIENT_CREATED',  'CLIENT', @nadia, 'Nadia Sultana',  NULL, UTC_TIMESTAMP(6) - INTERVAL 18 DAY),
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CASE_CREATED',    'CASE',   @c4, 'CASE-2026-0004 Unpaid invoices from a buyer',     NULL, UTC_TIMESTAMP(6) - INTERVAL 15 DAY),
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CLIENT_ARCHIVED', 'CLIENT', @kamal, 'Kamal Uddin',    NULL, UTC_TIMESTAMP(6) - INTERVAL 10 DAY),
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CASE_ARCHIVED',   'CASE',   @c1, 'CASE-2026-0001 Vehicle lease agreement check',    NULL, UTC_TIMESTAMP(6) - INTERVAL 10 DAY),
  (@firm, @member, 'Farah Karim',    'member@ishtique.test', 'CLIENT_CREATED',  'CLIENT', @imran, 'Imran Hossain',  NULL, UTC_TIMESTAMP(6) - INTERVAL 6 DAY),
  (@firm, @admin,  'Ishtique Ahmed', 'admin@ishtique.test',  'CASE_CREATED',    'CASE',   @c5, 'CASE-2026-0005 Design service contract template', NULL, UTC_TIMESTAMP(6) - INTERVAL 4 DAY),
  (@firm, @member, 'Farah Karim',    'member@ishtique.test', 'CASE_CREATED',    'CASE',   @c6, 'CASE-2026-0006 Factory rent agreement review',    NULL, UTC_TIMESTAMP(6) - INTERVAL 3 DAY);

COMMIT;
