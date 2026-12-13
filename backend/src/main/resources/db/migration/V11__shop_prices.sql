ALTER TABLE perfumes ADD COLUMN shop_price NUMERIC(12, 2);
ALTER TABLE perfumes ADD COLUMN shop_price_demo BOOLEAN NOT NULL DEFAULT FALSE;

-- Сохраняем прежний учебный сценарий заказов, перенося первую цену в собственный прайс.
UPDATE perfumes p
SET shop_price = o.price, shop_price_demo = TRUE
FROM offers o
WHERE o.perfume_id = p.id
  AND o.id = (SELECT MIN(id) FROM offers WHERE perfume_id = p.id);
