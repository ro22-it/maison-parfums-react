-- Учебный начальный остаток для перенесённого каталога. Каждая позиция отражена поставкой и партией.
INSERT INTO deliveries (supplier_id, delivery_number, delivered_at)
SELECT id, 'DEMO-INITIAL-CATALOG-2026', DATE '2026-12-08'
FROM suppliers ORDER BY id LIMIT 1;

INSERT INTO delivery_items (delivery_id, perfume_id, quantity, unit_cost)
SELECT d.id, pp.perfume_id, 10, 1000.00
FROM deliveries d
JOIN perfume_profiles pp ON true
WHERE d.delivery_number = 'DEMO-INITIAL-CATALOG-2026';

INSERT INTO batches (delivery_item_id, perfume_id, quantity_received, quantity_available, expires_at)
SELECT di.id, di.perfume_id, di.quantity, di.quantity, DATE '2030-12-31'
FROM delivery_items di
JOIN deliveries d ON d.id = di.delivery_id
WHERE d.delivery_number = 'DEMO-INITIAL-CATALOG-2026';
