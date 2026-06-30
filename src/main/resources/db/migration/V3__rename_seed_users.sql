-- V3__rename_seed_users.sql
-- Update seed user names and emails to Syam Sundera and Saritha Elakapalli

UPDATE users
SET email = 'syam@example.com', name = 'Syam Sundera'
WHERE id = '11111111-1111-1111-1111-111111111111';

UPDATE users
SET email = 'saritha@example.com', name = 'Saritha Elakapalli'
WHERE id = '22222222-2222-2222-2222-222222222222';

UPDATE calendars
SET name = 'Syam''s Calendar', description = 'Personal calendar for syam@example.com'
WHERE owner_id = '11111111-1111-1111-1111-111111111111';

UPDATE calendars
SET name = 'Saritha''s Calendar', description = 'Personal calendar for saritha@example.com'
WHERE owner_id = '22222222-2222-2222-2222-222222222222';
