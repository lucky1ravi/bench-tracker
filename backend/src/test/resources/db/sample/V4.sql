-- Sample rows for UpgradeTest, as the database is after V4. Made-up values only.
INSERT INTO users (id, company_id, email, name, role, password_hash)
VALUES ('00000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000001',
        'sample.recruiter@example.com', 'Sample recruiter', 'RECRUITER', 'not-a-real-hash'),
       ('00000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000001',
        'sample.manager@example.com', 'Sample manager', 'DELIVERY_MANAGER', 'not-a-real-hash');

INSERT INTO history (company_id, actor_id, action, subject, who_name, kind, record_id,
                     record_name, field, old_value, new_value)
VALUES ('00000000-0000-0000-0000-000000000001', NULL, 'Status', 'Sample recruiter',
        'System', 'USER', '00000000-0000-0000-0000-000000000004', 'Sample recruiter',
        'Status', 'Active', 'Deactivated');
