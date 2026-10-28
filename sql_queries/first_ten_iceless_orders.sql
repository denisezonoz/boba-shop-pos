SELECT sale_id, drink_id, topping_id, sale_date
FROM sales_history
WHERE ice_level_id = 1
ORDER BY sale_id
LIMIT 10;