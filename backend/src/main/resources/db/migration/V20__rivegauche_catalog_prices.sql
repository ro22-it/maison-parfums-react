-- Датированные снимки карточек магазина. Не заменяем цены, добавленные менеджером.
INSERT INTO offers (perfume_id, store_id, volume_ml, price, currency, product_url, price_condition,
                    checked_at, source, status)
SELECT p.id, s.id, 50, src.price, 'RUB', s.website_url || '/product/' || src.slug, src.terms,
       src.snapshot_at, 'MANUAL', 'ACTIVE'
FROM (VALUES
  ('light-blue', 12348.00, 'dolce-gabbana-light-blue-eau-de-toilette-50-1',
   'Санкт-Петербург · снимок страницы', TIMESTAMP '2026-12-08 00:00:00'),
  ('la-vie-est-belle', 10477.00, 'parfyumernaya-voda-lancome-la-vie-est-belle-9',
   'Из-за рубежа · Deste FZ-LLC · снимок страницы', TIMESTAMP '2026-12-07 00:00:00')
) AS src(key, price, slug, terms, snapshot_at)
JOIN perfumes p ON p.external_key = src.key
JOIN stores s ON s.website_url = 'https://rivegauche.ru'
ON CONFLICT (perfume_id, store_id, volume_ml) DO NOTHING;
