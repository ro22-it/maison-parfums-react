INSERT INTO stores (id, name, website_url) VALUES
    (4, 'Aroma-Butik', 'https://www.aroma-butik.ru'),
    (5, 'Randewoo', 'https://randewoo.ru');
SELECT setval(pg_get_serial_sequence('stores', 'id'), (SELECT MAX(id) FROM stores));

ALTER TABLE offers ADD COLUMN packaging VARCHAR(12) NOT NULL DEFAULT 'BOTTLE';
ALTER TABLE offers DROP CONSTRAINT uq_offer_perfume_store_volume;
ALTER TABLE offers ADD CONSTRAINT uq_offer_variant UNIQUE (perfume_id, store_id, volume_ml, packaging);

-- Снимки поисковой выдачи за 12 декабря. Дата приблизительная, скидки могут измениться.
INSERT INTO offers (perfume_id, store_id, volume_ml, price, currency, product_url, price_condition,
                    checked_at, source, status)
SELECT p.id, src.store_id, src.ml, src.price, 'RUB', s.website_url || '/product/' || src.slug,
       'EDT · скидка · снимок страницы', TIMESTAMP '2026-12-12 12:00:00', 'MANUAL', 'ACTIVE'
FROM (VALUES
    ('frag-1834', 4, 100, 2637, 'lalique-parfums-encre-noire/'),
    ('frag-1834', 5, 50, 3071, 'lalique-encre-noire-pour-homme'),
    ('frag-1834', 5, 100, 3520, 'lalique-encre-noire-pour-homme'),
    ('versace-pour-homme', 5, 30, 4388, 'versace-pour-homme'),
    ('versace-pour-homme', 5, 50, 5435, 'versace-pour-homme'),
    ('versace-pour-homme', 5, 100, 6872, 'versace-pour-homme'),
    ('versace-pour-homme', 5, 200, 11377, 'versace-pour-homme')
) AS src(key, store_id, ml, price, slug)
JOIN perfumes p ON p.external_key = src.key
JOIN stores s ON s.id = src.store_id;
