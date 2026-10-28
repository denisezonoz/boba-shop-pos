-- Evidence summary: run each block and screenshot the result.

-- 1. Number of weeks of sales history
SELECT
    MIN(sale_date::date) AS first_date,
    MAX(sale_date::date) AS last_date,
    CEIL((MAX(sale_date::date) - MIN(sale_date::date) + 1) / 7.0) AS weeks_of_sales_history
FROM sales_history;

-- 2. Total sales (orders + dollar amount)
SELECT
    COUNT(*) AS total_orders,
    SUM(total_price) AS total_sales
FROM sales_history;

-- 3. Peak day(s) and their sales (by highest daily $ total)
WITH daily_sales AS (
    SELECT
        sale_date::date AS sale_day,
        SUM(total_price) AS day_total
    FROM sales_history
    GROUP BY sale_date::date
), peak AS (
    SELECT MAX(day_total) AS peak_total FROM daily_sales
)
SELECT
    ds.sale_day,
    ds.day_total
FROM daily_sales AS ds
JOIN peak ON ds.day_total = peak.peak_total
ORDER BY ds.sale_day;

-- 3b. Just the count of peak days + the peak amount
WITH daily_sales AS (
    SELECT
        sale_date::date AS sale_day,
        SUM(total_price) AS day_total
    FROM sales_history
    GROUP BY sale_date::date
)
SELECT
    COUNT(*) AS number_of_peak_days,
    MAX(day_total) AS peak_sales
FROM daily_sales
WHERE day_total = (SELECT MAX(day_total) FROM daily_sales);

-- 4. Total menu item count (drink table)
SELECT COUNT(*) AS total_menu_items
FROM drink;
