-- Только для учебного магазина. Одна поставка, без пополнения уже существующих партий.
BEGIN;
WITH shipment AS (
    INSERT INTO deliveries (supplier_id, delivery_number, delivered_at)
    SELECT id, 'DEMO-FRAGRANTICA-2026', (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Moscow')::date
    FROM suppliers ORDER BY id LIMIT 1
    ON CONFLICT (delivery_number) DO NOTHING
    RETURNING id
), lines AS (
    INSERT INTO delivery_items (delivery_id, perfume_id, quantity, unit_cost)
    SELECT s.id, pp.perfume_id, 5, 1000.00
    FROM shipment s CROSS JOIN perfume_profiles pp
    WHERE NOT EXISTS (SELECT 1 FROM batches b WHERE b.perfume_id = pp.perfume_id)
    RETURNING id, perfume_id, quantity
)
INSERT INTO batches (delivery_item_id, perfume_id, quantity_received, quantity_available, expires_at)
SELECT id, perfume_id, quantity, quantity, (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Moscow')::date + 1095 FROM lines;

-- Единый учебный тариф для проверки оформления заказов и расчёта сумм.
UPDATE perfumes p SET shop_price = 1500.00, shop_price_demo = TRUE
WHERE p.shop_price IS NULL AND EXISTS (SELECT 1 FROM perfume_profiles pp WHERE pp.perfume_id = p.id);
COMMIT;
