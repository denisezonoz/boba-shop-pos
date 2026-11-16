-- Adds the tax_amount column to an existing database without reseeding (keeps sales
-- history). SCRUM-137. Stored the same way as tip_amount: only the order's first
-- sales_history row carries the order's tax, so summing it counts it once.
-- Run once from the repo root:
--   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_order_tax.sql
-- A fresh seed with tables.sql already includes tax_amount, so this is only for the live database.

ALTER TABLE sales_history
    ADD COLUMN IF NOT EXISTS tax_amount NUMERIC(5,2) NOT NULL DEFAULT 0;
