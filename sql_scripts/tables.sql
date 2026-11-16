DROP SEQUENCE IF EXISTS sales_order_id_seq;
DROP TABLE IF EXISTS sale_topping, sales_history, drink_ingredient, drink, topping,
    sweetness, ice_level, inventory, employees, customers CASCADE;

CREATE TABLE inventory (
    item_id SERIAL PRIMARY KEY,
    name    TEXT NOT NULL UNIQUE,
    stock   INT  NOT NULL CHECK (stock >= 0),  -- servings remaining
    min_stock INT NOT NULL DEFAULT 0 CHECK (min_stock >= 0)  -- restock when stock falls below this
);

CREATE TABLE drink (
    drink_id SERIAL PRIMARY KEY,
    name     TEXT NOT NULL UNIQUE,
    category TEXT NOT NULL,                    -- Milk Tea, Fruit Tea, Matcha Tea, Blended
    price    NUMERIC(5,2) NOT NULL,            -- current menu price
    sold_out BOOLEAN NOT NULL DEFAULT FALSE    -- manually set by a manager; unrelated to inventory stock
);

CREATE TABLE drink_ingredient (
    drink_id INT REFERENCES drink(drink_id),
    item_id  INT REFERENCES inventory(item_id),
    PRIMARY KEY (drink_id, item_id)
);

CREATE TABLE topping (
    topping_id SERIAL PRIMARY KEY,
    item_id    INT NOT NULL REFERENCES inventory(item_id),
    name       TEXT NOT NULL UNIQUE,
    price      NUMERIC(5,2) NOT NULL
);

CREATE TABLE sweetness (
    sweetness_id SERIAL PRIMARY KEY,
    item_id      INT REFERENCES inventory(item_id),  -- Sugar Syrup; NULL for 0%
    percent      INT NOT NULL UNIQUE                 -- 0, 30, 50, 80, 100
);

CREATE TABLE ice_level (
    ice_level_id SERIAL PRIMARY KEY,
    item_id      INT REFERENCES inventory(item_id),  -- Ice; NULL for No Ice
    name         TEXT NOT NULL UNIQUE                -- No Ice, Less, Regular
);

CREATE TABLE employees (
    employee_id SERIAL PRIMARY KEY,
    name        TEXT NOT NULL,
    position    TEXT NOT NULL                        -- Cashier, Barista, Manager
);

CREATE TABLE customers (
    cus_id    SERIAL PRIMARY KEY,
    cus_lname TEXT NOT NULL,
    cus_fname TEXT NOT NULL
);

CREATE TABLE sales_history (
    sale_id       SERIAL PRIMARY KEY,
    order_id      INT,                                     -- drinks in the same order share this
    employee_id   INT REFERENCES employees(employee_id),          -- NULL = self-serve kiosk order
    customer_id   INT REFERENCES customers(cus_id),         -- NULL = walk-in (0..1)
    sale_date     TIMESTAMP NOT NULL,
    drink_id      INT NOT NULL REFERENCES drink(drink_id),
    ice_level_id  INT NOT NULL REFERENCES ice_level(ice_level_id),
    sweetness_id  INT NOT NULL REFERENCES sweetness(sweetness_id),
    topping_id    INT REFERENCES topping(topping_id),      -- NULL = no topping
    drink_price   NUMERIC(5,2) NOT NULL,                   -- price at time of sale
    topping_price NUMERIC(5,2) NOT NULL DEFAULT 0,         -- price at time of sale
    tip_amount    NUMERIC(5,2) NOT NULL DEFAULT 0,
    tax_amount    NUMERIC(5,2) NOT NULL DEFAULT 0,
    total_price   NUMERIC(6,2) GENERATED ALWAYS AS (drink_price + topping_price) STORED
);

CREATE INDEX idx_sales_date ON sales_history(sale_date);

-- one row per topping on a drink (a drink can have many toppings)
CREATE TABLE sale_topping (
    sale_id       INT NOT NULL REFERENCES sales_history(sale_id) ON DELETE CASCADE,
    topping_id    INT NOT NULL REFERENCES topping(topping_id),
    topping_price NUMERIC(5,2) NOT NULL,                   -- price at time of sale
    PRIMARY KEY (sale_id, topping_id)
);

-- hands out a new order_id at each checkout
CREATE SEQUENCE sales_order_id_seq;

-- inventory
\copy inventory (item_id, name, stock, min_stock) FROM 'data/inventory.csv' WITH (FORMAT csv, HEADER true)

-- drinks
\copy drink (drink_id, name, category, price) FROM 'data/drink.csv' WITH (FORMAT csv, HEADER true)

-- employees
\copy employees (employee_id, name, position) FROM 'data/employees.csv' WITH (FORMAT csv, HEADER true)

-- customers
\copy customers (cus_id, cus_lname, cus_fname) FROM 'data/customers.csv' WITH (FORMAT csv, HEADER true)

-- toppings
\copy topping (topping_id, item_id, name, price) FROM 'data/topping.csv' WITH (FORMAT csv, HEADER true)

-- sweetness
\copy sweetness (sweetness_id, item_id, percent) FROM 'data/sweetness.csv' WITH (FORMAT csv, HEADER true)

-- ice levels
\copy ice_level (ice_level_id, item_id, name) FROM 'data/ice_level.csv' WITH (FORMAT csv, HEADER true)

-- drink ingredients
\copy drink_ingredient (drink_id, item_id) FROM 'data/drink_ingredient.csv' WITH (FORMAT csv, HEADER true)

-- sales history
\copy sales_history (sale_id, employee_id, customer_id, sale_date, drink_id, ice_level_id, sweetness_id, topping_id, drink_price, topping_price, tip_amount) FROM 'data/sales_history.csv' WITH (FORMAT csv, HEADER true)

-- seeded sales are one drink per order, so each row is its own order
UPDATE sales_history SET order_id = sale_id;
ALTER TABLE sales_history ALTER COLUMN order_id SET NOT NULL;
CREATE INDEX idx_sales_order ON sales_history(order_id);

-- copy each seeded sale's single topping into sale_topping
INSERT INTO sale_topping (sale_id, topping_id, topping_price)
SELECT sale_id, topping_id, topping_price FROM sales_history WHERE topping_id IS NOT NULL;

--
SELECT setval(
    pg_get_serial_sequence('inventory', 'item_id'),
    COALESCE((SELECT MAX(item_id) FROM inventory), 1)
);

SELECT setval(
    pg_get_serial_sequence('drink', 'drink_id'),
    COALESCE((SELECT MAX(drink_id) FROM drink), 1)
);

SELECT setval(
    pg_get_serial_sequence('topping', 'topping_id'),
    COALESCE((SELECT MAX(topping_id) FROM topping), 1)
);

SELECT setval(
    pg_get_serial_sequence('sweetness', 'sweetness_id'),
    COALESCE((SELECT MAX(sweetness_id) FROM sweetness), 1)
);

SELECT setval(
    pg_get_serial_sequence('ice_level', 'ice_level_id'),
    COALESCE((SELECT MAX(ice_level_id) FROM ice_level), 1)
);

SELECT setval(
    pg_get_serial_sequence('employees', 'employee_id'),
    COALESCE((SELECT MAX(employee_id) FROM employees), 1)
);

SELECT setval(
    pg_get_serial_sequence('customers', 'cus_id'),
    COALESCE((SELECT MAX(cus_id) FROM customers), 1)
);

SELECT setval(
    pg_get_serial_sequence('sales_history', 'sale_id'),
    COALESCE((SELECT MAX(sale_id) FROM sales_history), 1)
);

SELECT setval(
    'sales_order_id_seq',
    COALESCE((SELECT MAX(order_id) FROM sales_history), 1)
);