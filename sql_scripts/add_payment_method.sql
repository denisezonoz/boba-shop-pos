-- Records how a customer paid (SCRUM-93). add_orders_table.sql already creates this
-- column on a fresh run; this is a no-op safety net for a database created before it.
-- Run once from the repo root:
--   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_payment_method.sql

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS payment_method TEXT;