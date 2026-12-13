-- 1. Каталог с брендом и текущим остатком
SELECT p.id, p.name, b.name AS brand, ps.available_quantity, ps.is_stop_listed
FROM perfumes p
JOIN brands b ON b.id = p.brand_id
JOIN perfume_stock ps ON ps.perfume_id = p.id
WHERE p.is_active = true
ORDER BY b.name, p.name;

-- 2. Поиск по названию или бренду
SELECT p.id, p.name, b.name AS brand
FROM perfumes p JOIN brands b ON b.id = p.brand_id
WHERE p.name ILIKE '%rose%' OR b.name ILIKE '%rose%';

-- 3. FEFO: доступные партии конкретного аромата
SELECT id, perfume_id, quantity_available, expires_at
FROM stock_batches
WHERE perfume_id = :perfume_id AND quantity_available > 0 AND expires_at >= CURRENT_DATE
ORDER BY expires_at, id;

-- 4. Товары с близким сроком годности
SELECT p.name, sb.quantity_available, sb.expires_at
FROM stock_batches sb JOIN perfumes p ON p.id = sb.perfume_id
WHERE sb.quantity_available > 0 AND sb.expires_at <= CURRENT_DATE + INTERVAL '30 days'
ORDER BY sb.expires_at;

-- 5. Сводка остатков по брендам
SELECT b.name AS brand, SUM(ps.available_quantity) AS total_quantity
FROM perfume_stock ps JOIN perfumes p ON p.id = ps.perfume_id JOIN brands b ON b.id = p.brand_id
GROUP BY b.name ORDER BY total_quantity DESC;

-- 6. Сравнение предложений магазинов
SELECT p.name, s.name AS store, po.volume_ml, po.price, po.product_url
FROM price_offers po JOIN perfumes p ON p.id = po.perfume_id JOIN stores s ON s.id = po.store_id
WHERE po.perfume_id = :perfume_id ORDER BY po.volume_ml, po.price;

-- 7. Добавление поставки и партии (выполняется транзакцией backend)
INSERT INTO deliveries (supplier_id, delivery_number) VALUES (:supplier_id, :delivery_number);

-- 8. Безопасное списание FEFO для одной единицы товара
WITH first_batch AS (
  SELECT id FROM stock_batches
  WHERE perfume_id = :perfume_id AND quantity_available > 0 AND expires_at >= CURRENT_DATE
  ORDER BY expires_at, id FOR UPDATE SKIP LOCKED LIMIT 1
)
UPDATE stock_batches sb SET quantity_available = quantity_available - 1
FROM first_batch fb WHERE sb.id = fb.id RETURNING sb.id, sb.expires_at;

-- 9. Удаление избранного
DELETE FROM favorites WHERE user_id = :user_id AND perfume_id = :perfume_id;

-- 10. Изменение цены предложения
UPDATE price_offers SET price = :price, checked_at = now() WHERE id = :offer_id;
