-- SCRUM-24: one row per order. Safe to run before the new code ships:
-- old code keeps working; it just won't create orders rows until updated.
-- Run once: psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_orders_table.sql
BEGIN;

CREATE TABLE IF NOT EXISTS orders (
    order_id       INT PRIMARY KEY DEFAULT nextval('sales_order_id_seq'),
    source         TEXT NOT NULL CHECK (source IN ('cashier', 'kiosk')),
    payment_method TEXT,                                  -- SCRUM-93
    created_at     TIMESTAMP NOT NULL DEFAULT date_trunc('second', CURRENT_TIMESTAMP),
    completed_at   TIMESTAMP                              -- NULL = active on Kitchen Display
);

-- Historical orders count as already completed so they never show as active tickets.
INSERT INTO orders (order_id, source, created_at, completed_at)
SELECT order_id, 'cashier', MIN(sale_date), MIN(sale_date)
FROM sales_history GROUP BY order_id
ON CONFLICT (order_id) DO NOTHING;

CREATE INDEX IF NOT EXISTS idx_orders_open      ON orders(created_at) WHERE completed_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_orders_completed ON orders(completed_at);

COMMIT;
