-- V2__seed_data.sql
-- Seed data for local development / demo

INSERT INTO users (id, email, name) VALUES
    ('11111111-1111-1111-1111-111111111111', 'alice@example.com', 'Alice Johnson'),
    ('22222222-2222-2222-2222-222222222222', 'bob@example.com',   'Bob Smith');

INSERT INTO calendars (id, name, description, owner_id) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Alice''s Calendar', 'Personal calendar for alice@example.com', '11111111-1111-1111-1111-111111111111'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Bob''s Calendar',   'Personal calendar for bob@example.com',   '22222222-2222-2222-2222-222222222222');
