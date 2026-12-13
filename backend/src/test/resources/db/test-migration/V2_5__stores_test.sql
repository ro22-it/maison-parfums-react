INSERT INTO stores (name, website_url) VALUES
 ('Aroma-Butik', 'https://www.aroma-butik.ru'), ('Randewoo', 'https://randewoo.ru');
ALTER TABLE offers ADD COLUMN packaging VARCHAR(12) NOT NULL DEFAULT 'BOTTLE';
CREATE TABLE perfume_profiles (perfume_id BIGINT PRIMARY KEY, profile VARCHAR(2000));
