-- Adds the min_stock column to an existing database without reseeding (keeps sales history).
-- Run once from the repo root:
--   psql -h csce-315-db.engr.tamu.edu -U squad_31 -d squad_31_db -f sql_scripts/add_min_stock.sql
-- A fresh seed with tables.sql already includes min_stock, so this is only for the live database.

ALTER TABLE inventory
    ADD COLUMN IF NOT EXISTS min_stock INT NOT NULL DEFAULT 0 CHECK (min_stock >= 0);

UPDATE inventory SET min_stock = 100 WHERE name = 'Black Tea';
UPDATE inventory SET min_stock = 100 WHERE name = 'Green Tea';
UPDATE inventory SET min_stock = 50 WHERE name = 'Oolong Tea';
UPDATE inventory SET min_stock = 50 WHERE name = 'Thai Tea';
UPDATE inventory SET min_stock = 60 WHERE name = 'Coffee';
UPDATE inventory SET min_stock = 80 WHERE name = 'Whole Milk';
UPDATE inventory SET min_stock = 120 WHERE name = 'Non-Dairy Creamer';
UPDATE inventory SET min_stock = 30 WHERE name = 'Condensed Milk';
UPDATE inventory SET min_stock = 70 WHERE name = 'Matcha Powder';
UPDATE inventory SET min_stock = 50 WHERE name = 'Taro Powder';
UPDATE inventory SET min_stock = 75 WHERE name = 'Oreo Crumbs';
UPDATE inventory SET min_stock = 40 WHERE name = 'Honey';
UPDATE inventory SET min_stock = 30 WHERE name = 'Hokkaido Syrup';
UPDATE inventory SET min_stock = 200 WHERE name = 'Sugar Syrup';
UPDATE inventory SET min_stock = 60 WHERE name = 'Mango Puree';
UPDATE inventory SET min_stock = 50 WHERE name = 'Strawberry Puree';
UPDATE inventory SET min_stock = 30 WHERE name = 'Passion Fruit Puree';
UPDATE inventory SET min_stock = 30 WHERE name = 'Lychee Syrup';
UPDATE inventory SET min_stock = 30 WHERE name = 'Peach Syrup';
UPDATE inventory SET min_stock = 30 WHERE name = 'Pineapple Puree';
UPDATE inventory SET min_stock = 30 WHERE name = 'Coconut Milk';
UPDATE inventory SET min_stock = 25 WHERE name = 'Lemon Juice';
UPDATE inventory SET min_stock = 150 WHERE name = 'Pearls';
UPDATE inventory SET min_stock = 40 WHERE name = 'Lychee Jelly';
UPDATE inventory SET min_stock = 30 WHERE name = 'Coffee Jelly';
UPDATE inventory SET min_stock = 30 WHERE name = 'Crystal Boba';
UPDATE inventory SET min_stock = 30 WHERE name = 'Honey Jelly';
UPDATE inventory SET min_stock = 40 WHERE name = 'Pudding';
UPDATE inventory SET min_stock = 20 WHERE name = 'Mango Popping Boba';
UPDATE inventory SET min_stock = 20 WHERE name = 'Strawberry Popping Boba';
UPDATE inventory SET min_stock = 40 WHERE name = 'Ice Cream';
UPDATE inventory SET min_stock = 30 WHERE name = 'Crema';
UPDATE inventory SET min_stock = 400 WHERE name = 'Ice';
UPDATE inventory SET min_stock = 500 WHERE name = 'Cup';
UPDATE inventory SET min_stock = 500 WHERE name = 'Sealing Film';
UPDATE inventory SET min_stock = 500 WHERE name = 'Boba Straw';
UPDATE inventory SET min_stock = 1000 WHERE name = 'Napkin';