ALTER TABLE offers ADD COLUMN source VARCHAR(10) NOT NULL DEFAULT 'DEMO';
ALTER TABLE offers ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE perfumes ADD COLUMN shop_price NUMERIC(12, 2);
ALTER TABLE perfumes ADD COLUMN shop_price_demo BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE perfumes p SET shop_price = (SELECT price FROM offers WHERE perfume_id = p.id ORDER BY id LIMIT 1),
                      shop_price_demo = TRUE
WHERE EXISTS (SELECT 1 FROM offers WHERE perfume_id = p.id);
