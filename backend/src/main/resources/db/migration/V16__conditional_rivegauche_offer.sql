-- Цена Рив Гош проверена 9 декабря 2026 года для Dior Sauvage EDT 30 мл.
ALTER TABLE offers ADD COLUMN price_condition VARCHAR(200);

INSERT INTO offers (perfume_id, store_id, volume_ml, price, currency, product_url, price_condition,
                    checked_at, source, status)
SELECT p.id, s.id, 30, 9150.00, 'RUB', 'https://rivegauche.ru/product/dior-sauvage-30',
       'По золотой карте', TIMESTAMP '2026-12-09 00:00:00', 'MANUAL', 'ACTIVE'
FROM perfumes p
JOIN stores s ON s.website_url = 'https://rivegauche.ru'
WHERE p.external_key = 'sauvage'
  AND NOT EXISTS (
    SELECT 1 FROM offers o WHERE o.perfume_id = p.id AND o.store_id = s.id AND o.volume_ml = 30
  );
