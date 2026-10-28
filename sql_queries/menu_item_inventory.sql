\prompt 'Enter menu item name: ' given_menu_item
\set QUIET 1
\pset tuples_only on
\pset format unaligned

SELECT COALESCE((
	SELECT
		d.name || ' uses ' || COUNT(DISTINCT i.item_id)::text || ' items'
	FROM drink AS d
	LEFT JOIN drink_ingredient AS di ON di.drink_id = d.drink_id
	LEFT JOIN inventory AS i ON i.item_id = di.item_id
	WHERE LOWER(d.name) = LOWER(:'given_menu_item')
	GROUP BY d.name
), 'Menu item not found.');

\pset tuples_only off
\pset format aligned
\set QUIET 0