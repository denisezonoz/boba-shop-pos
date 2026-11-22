-- Loyalty program (SCRUM-91). One account per customer, keyed by their lowercased
-- Google email, so signing in with Google always loads the same points (SCRUM-159).
-- Orders placed by a signed-in customer record who earned/redeemed points.
-- Run once from the repo root:
--   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_loyalty.sql
-- Like orders itself, this is a live-database-only migration (tables.sql does not
-- include the orders table; see README).
BEGIN;

CREATE TABLE IF NOT EXISTS loyalty_account (
    email           TEXT PRIMARY KEY,                              -- lowercased Google email
    name            TEXT,
    points          INT NOT NULL DEFAULT 0 CHECK (points >= 0),    -- spendable balance
    lifetime_points INT NOT NULL DEFAULT 0 CHECK (lifetime_points >= 0), -- sets the tier; never goes down
    visits          INT NOT NULL DEFAULT 0 CHECK (visits >= 0),
    created_at      TIMESTAMP NOT NULL DEFAULT date_trunc('second', CURRENT_TIMESTAMP),
    last_order_at   TIMESTAMP
);

ALTER TABLE orders ADD COLUMN IF NOT EXISTS loyalty_email   TEXT REFERENCES loyalty_account(email);
ALTER TABLE orders ADD COLUMN IF NOT EXISTS points_earned   INT NOT NULL DEFAULT 0;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS points_redeemed INT NOT NULL DEFAULT 0;

COMMIT;
