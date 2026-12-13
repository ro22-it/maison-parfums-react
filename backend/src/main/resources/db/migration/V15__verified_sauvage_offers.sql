-- Цены сверены по конкретным карточкам Золотого яблока 9 декабря 2026 года.
INSERT INTO offers (perfume_id, store_id, volume_ml, price, currency, product_url, checked_at, source, status)
SELECT p.id, s.id, verified.volume_ml, verified.price, 'RUB', verified.product_url,
       TIMESTAMP '2026-12-09 00:00:00', 'MANUAL', 'ACTIVE'
FROM (VALUES
    ('sauvage-edp', 60, 12200.00, 'https://goldapple.ru/7195500010-sauvage'),
    ('sauvage-elixir', 100, 28600.00, 'https://goldapple.ru/19000123483-sauvage-elixir'),
    ('sauvage-parfum', 60, 14550.00, 'https://goldapple.ru/7192400022-sauvage')
) AS verified(external_key, volume_ml, price, product_url)
JOIN perfumes p ON p.external_key = verified.external_key
JOIN stores s ON s.website_url = 'https://goldapple.ru'
WHERE NOT EXISTS (
    SELECT 1 FROM offers o
    WHERE o.perfume_id = p.id AND o.store_id = s.id AND o.volume_ml = verified.volume_ml
);
