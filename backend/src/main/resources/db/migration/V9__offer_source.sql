ALTER TABLE offers ADD COLUMN source VARCHAR(10) NOT NULL DEFAULT 'DEMO';

-- Старые ссылки на конкретные карточки считаем введёнными вручную.
UPDATE offers o SET source = 'MANUAL'
FROM stores s
WHERE o.store_id = s.id
  AND trim(trailing '/' from o.product_url) <> trim(trailing '/' from s.website_url);
