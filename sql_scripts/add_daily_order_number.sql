-- Adds a short per-day ticket number for Kitchen Display tickets and kiosk/cashier
-- confirmations, so customers and staff see an easy-to-remember number instead of
-- the ever-increasing internal order id (SCRUM-182). orders.order_id stays the real
-- primary/join key; daily_number is only for display and resets to 1 each business day.
-- Run once from the repo root:
--   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_daily_order_number.sql
-- Like orders itself, this is a live-database-only migration — tables.sql intentionally
-- does not include the orders table (see README), so it doesn't include this either.

CREATE TABLE IF NOT EXISTS daily_order_counter (
    business_date DATE PRIMARY KEY,
    next_number   INT NOT NULL DEFAULT 0
);

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS daily_number INT;
