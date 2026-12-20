-- LOCAL ONLY (loaded by the "local" profile). Fictional employers and users for trying the app.
INSERT INTO employer (employer_id, legal_name) VALUES
    ('EMP-000001', 'Acme Manufacturing Inc.'),
    ('EMP-000002', 'Globex Health Systems'),
    ('EMP-000003', 'Initech Software LLC');

INSERT INTO app_user (user_id, email, first_name, last_name, role, status, tpa_firm_id) VALUES
    ('USR-ASSOC001', 'associate@local.test', 'Asha',  'Associate', 'ASSOCIATE', 'ACTIVE', NULL),
    ('USR-TPA00001', 'tpa@local.test',       'Tariq', 'Admin',     'TPA',       'ACTIVE', 'TPA-001'),
    ('USR-FP000001', 'fp@local.test',        'Fiona', 'Planner',   'FP',        'ACTIVE', NULL),
    ('USR-PEND0001', 'pending@local.test',   'Pat',   'Pending',   'TPA',       'PENDING_ACTIVATION', 'TPA-002');

INSERT INTO user_employer_access (user_id, employer_id) VALUES
    ('USR-TPA00001', 'EMP-000001'),
    ('USR-TPA00001', 'EMP-000002'),
    ('USR-FP000001', 'EMP-000003'),
    ('USR-PEND0001', 'EMP-000001');
