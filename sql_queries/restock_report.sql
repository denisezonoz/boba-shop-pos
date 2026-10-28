-- Restock report: inventory items whose current stock is below the minimum to keep on hand.
SELECT item_id, name, stock, min_stock, min_stock - stock AS amount_needed
FROM inventory
WHERE stock < min_stock
ORDER BY amount_needed DESC, name;