-- V2__seed_data.sql
-- Seed data for local development / demo

INSERT INTO users (id, email, name) VALUES
    ('11111111-1111-1111-1111-111111111111', 'syam@example.com',   'Syam Sundera'),
    ('22222222-2222-2222-2222-222222222222', 'sarith@example.com', 'Sarith Elakapalli');

INSERT INTO calendars (id, name, description, owner_id) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Syam''s Calendar',   'Personal calendar for syam@example.com',   '11111111-1111-1111-1111-111111111111'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Sarith''s Calendar', 'Personal calendar for sarith@example.com', '22222222-2222-2222-2222-222222222222');
