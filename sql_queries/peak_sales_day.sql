-- ask user for month and day
\prompt 'Enter month (1-12): ' month
\prompt 'Enter day (1-31): ' day

-- Find the 10 largest orders on the selected day and return their combined total
SELECT SUM(total_price) AS top_10_sales_total
FROM (
    SELECT total_price
    FROM sales_history
    WHERE EXTRACT(MONTH FROM sale_date) = :month
      AND EXTRACT(DAY FROM sale_date) = :day
    ORDER BY total_price DESC
    LIMIT 10
) AS top_10_sales;