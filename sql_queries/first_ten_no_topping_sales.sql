SELECT sale_id, customer_id, drink_id, ice_level_id, sweetness_id, topping_id, tip_amount, total_price
FROM sales_history
WHERE topping_id IS NULL
ORDER BY sale_id
LIMIT 10;