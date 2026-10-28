\prompt 'Enter dataset week (1-52): ' selected_week
\set QUIET 1
\pset tuples_only on
\pset format unaligned

WITH bounds AS (
	SELECT
		MIN(sale_date::date) AS first_date,
		MAX(sale_date::date) AS last_date
	FROM sales_history
), selected AS (
	SELECT :'selected_week'::int AS week_number
), week_sales AS (
	SELECT
		COUNT(sh.sale_id) AS order_count,
		bounds.first_date + ((selected.week_number - 1) * 7) AS week_start,
		CASE
			WHEN selected.week_number = 52 THEN bounds.last_date
			ELSE LEAST(bounds.first_date + (selected.week_number * 7) - 1, bounds.last_date)
		END AS week_end
	FROM selected
	CROSS JOIN bounds
	LEFT JOIN sales_history AS sh
		ON selected.week_number BETWEEN 1 AND 52
		AND sh.sale_date::date >= bounds.first_date + ((selected.week_number - 1) * 7)
		AND sh.sale_date::date <= CASE
			WHEN selected.week_number = 52 THEN bounds.last_date
			ELSE LEAST(bounds.first_date + (selected.week_number * 7) - 1, bounds.last_date)
		END
	GROUP BY selected.week_number, bounds.first_date, bounds.last_date
)
SELECT CASE
	WHEN selected.week_number NOT BETWEEN 1 AND 52 THEN
		'Invalid week. Enter a value from 1 to 52.'
	WHEN week_sales.week_start > week_sales.week_end THEN
		'Week ' || selected.week_number || ' is outside the sales date range.'
	ELSE
		'Week ' || selected.week_number || ' (' ||
		TO_CHAR(week_sales.week_start, 'YYYY-MM-DD') || ' to ' ||
		TO_CHAR(week_sales.week_end, 'YYYY-MM-DD') || ') has ' ||
		week_sales.order_count || ' orders.'
END
FROM selected
CROSS JOIN week_sales;

\pset tuples_only off
\pset format aligned
\set QUIET 0
