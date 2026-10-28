\prompt 'Enter hour (0-23): ' selected_hour
\set QUIET 1
\pset tuples_only on
\pset format unaligned

WITH selected AS (
	SELECT :'selected_hour'::int AS hour
), hour_sales AS (
	SELECT
		COUNT(sh.sale_id) AS order_count,
		COALESCE(SUM(sh.drink_price + sh.topping_price), 0) AS total_sales
	FROM sales_history AS sh
	CROSS JOIN selected
	WHERE EXTRACT(HOUR FROM sh.sale_date)::int = selected.hour
)
SELECT CASE
	WHEN selected.hour BETWEEN 0 AND 23 THEN
		(CASE WHEN selected.hour % 12 = 0 THEN 12 ELSE selected.hour % 12 END)::text ||
		CASE WHEN selected.hour < 12 THEN 'am' ELSE 'pm' END ||
		' has ' || hour_sales.order_count ||
		' orders totaling $' || TO_CHAR(hour_sales.total_sales, 'FM999,999,999,990.00')
	ELSE 'Invalid hour. Enter a value from 0 to 23.'
END
FROM selected
CROSS JOIN hour_sales;

\pset tuples_only off
\pset format aligned
\set QUIET 0
