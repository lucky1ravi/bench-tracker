-- Sample rows for UpgradeTest, as the database is after V5. Made-up values only.
INSERT INTO skills (id, company_id, name, name_key)
VALUES ('00000000-0000-0000-0000-000000000006', '00000000-0000-0000-0000-000000000001',
        'Sample skill', 'sample skill');

INSERT INTO positions (id, company_id, code_name, title, location, location_key, status,
                       opened_on)
VALUES ('00000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000001',
        'Sample project', 'Sample title', 'Sample city', 'sample city', 'OPEN',
        DATE '2026-01-15');

INSERT INTO position_skills (company_id, position_id, skill_id)
VALUES ('00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000007',
        '00000000-0000-0000-0000-000000000006');
