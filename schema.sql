-- Run with: psql postgres -f schema.sql
-- If you use different database names, update the two \connect lines below.

\connect narayana_demo_one

CREATE SCHEMA IF NOT EXISTS demo;

CREATE TABLE IF NOT EXISTS demo.database_one_items (
    id BIGSERIAL PRIMARY KEY,
    item_value TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

\connect narayana_demo_two

CREATE SCHEMA IF NOT EXISTS demo;

CREATE TABLE IF NOT EXISTS demo.database_two_items (
    id BIGSERIAL PRIMARY KEY,
    item_value TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
