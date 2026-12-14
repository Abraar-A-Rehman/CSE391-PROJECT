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
