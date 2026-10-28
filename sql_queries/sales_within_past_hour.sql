SELECT sale_id, employee_id, sale_date
FROM sales_history
WHERE sale_date >= LOCALTIMESTAMP - INTERVAL '1 hour';