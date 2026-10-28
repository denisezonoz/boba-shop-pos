SELECT sale_id, drink_id, sweetness_id, topping_id, tip_amount, sale_date, ice_level_id
FROM sales_history
WHERE employee_id = 4
ORDER BY sale_id
LIMIT 20;