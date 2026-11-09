-- Allows sales_history.employee_id to be NULL for self-serve kiosk orders
-- (no cashier is logged in), without reseeding (keeps sales history). SCRUM-36.
-- Run once from the repo root:
--   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_kiosk_orders.sql
-- A fresh seed with tables.sql already allows NULL, so this is only for the live database.

ALTER TABLE sales_history
    ALTER COLUMN employee_id DROP NOT NULL;
