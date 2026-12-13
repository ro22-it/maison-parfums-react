-- Цена сверена с карточкой Золотого яблока 8 декабря 2026 года; это снимок, а не автоматическое обновление.
INSERT INTO offers (perfume_id, store_id, volume_ml, price, currency, product_url, checked_at, source, status)
SELECT p.id, s.id, 30, 9150.00, 'RUB', 'https://goldapple.ru/19760334956-sauvage',
       TIMESTAMP '2026-12-08 12:00:00', 'MANUAL', 'ACTIVE'
FROM perfumes p
JOIN stores s ON s.website_url = 'https://goldapple.ru'
WHERE p.external_key = 'sauvage'
  AND NOT EXISTS (
      SELECT 1 FROM offers o
      WHERE o.perfume_id = p.id AND o.store_id = s.id AND o.volume_ml = 30
  );
