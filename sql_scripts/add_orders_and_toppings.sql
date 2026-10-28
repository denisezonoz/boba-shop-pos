-- Lets one order hold many drinks, and one drink hold many toppings,
-- on an existing database without reseeding (keeps sales history).
-- Run once from the repo root:
--   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_orders_and_toppings.sql
-- A fresh seed with tables.sql already includes these changes, so this is only for the live database.

BEGIN;

-- 1. Group drinks into orders. Existing rows were one drink each, so each becomes its own order.
ALTER TABLE sales_history ADD COLUMN IF NOT EXISTS order_id INT;
UPDATE sales_history SET order_id = sale_id WHERE order_id IS NULL;
ALTER TABLE sales_history ALTER COLUMN order_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_sales_order ON sales_history(order_id);

CREATE SEQUENCE IF NOT EXISTS sales_order_id_seq;
SELECT setval('sales_order_id_seq', COALESCE((SELECT MAX(order_id) FROM sales_history), 1));

-- 2. One row per topping on a drink.
CREATE TABLE IF NOT EXISTS sale_topping (
    sale_id       INT NOT NULL REFERENCES sales_history(sale_id) ON DELETE CASCADE,
    topping_id    INT NOT NULL REFERENCES topping(topping_id),
    topping_price NUMERIC(5,2) NOT NULL,
    PRIMARY KEY (sale_id, topping_id)
);

INSERT INTO sale_topping (sale_id, topping_id, topping_price)
SELECT sale_id, topping_id, topping_price FROM sales_history WHERE topping_id IS NOT NULL
ON CONFLICT DO NOTHING;

COMMIT;