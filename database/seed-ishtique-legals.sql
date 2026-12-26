-- =====================================================================
-- Client Manager: demo firm "Ishtique Legals" (add to an EXISTING database)
-- =====================================================================
-- Import this ONCE in phpMyAdmin. It only adds rows: nothing is dropped,
-- changed or deleted. The tables must already exist (schema.sql or backend).
--
-- Do NOT import it after the newer seed.sql, which already contains this firm.
-- If the firm is already there, the import stops with "Duplicate entry" and
-- adds nothing.
--
-- Demo logins (password for all: Password123)
--   admin@ishtique.test  (Admin)
--   member@ishtique.test (Member)
--   client@ishtique.test (Client portal, linked to client Rafi Chowdhury)
--
-- The database chooses the ids, so they cannot clash with your own data.
-- =====================================================================

USE clientapp;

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
