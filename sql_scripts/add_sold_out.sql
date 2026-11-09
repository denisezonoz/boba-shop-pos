-- Adds the sold_out column to an existing database without reseeding (keeps sales history). SCRUM-92.
-- Run once from the repo root:
--   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_sold_out.sql
-- A fresh seed with tables.sql already includes sold_out, so this is only for the live database.

ALTER TABLE drink
    ADD COLUMN IF NOT EXISTS sold_out BOOLEAN NOT NULL DEFAULT FALSE;
