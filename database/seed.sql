-- Учебные данные. Все имена и контакты вымышлены.
INSERT INTO brands (name, country) VALUES
  ('Maison Margiela', 'Франция'), ('Tom Ford', 'США'), ('Dior', 'Франция'),
  ('Chanel', 'Франция'), ('Creed', 'Великобритания'), ('Yves Saint Laurent', 'Франция'),
  ('Maison Francis Kurkdjian', 'Франция'), ('Parfums de Marly', 'Франция'),
  ('Le Labo', 'США'), ('Kilian', 'Франция')
ON CONFLICT (name) DO NOTHING;

INSERT INTO suppliers (name, contact_email, phone) VALUES
  ('Учебный поставщик «Арома»', 'supplier@example.test', '+7 900 000-00-01'),
  ('Дистрибьютор «Нота»', 'nota@example.test', '+7 900 000-00-02')
ON CONFLICT (name) DO NOTHING;

INSERT INTO stores (name, base_url) VALUES
  ('Золотое яблоко', 'https://goldapple.ru'),
  ('Л''Этуаль', 'https://www.letoile.ru'),
  ('Aroma-Butik', 'https://aroma-butik.ru')
ON CONFLICT (name) DO NOTHING;

-- Пароли здесь намеренно не используются: backend должен вставлять только Argon2/BCrypt-хэши.
INSERT INTO users (email, password_hash, display_name, role) VALUES
  ('admin@example.test', '$2a$12$REPLACE_WITH_BCRYPT_HASH', 'Администратор', 'ADMIN'),
  ('manager@example.test', '$2a$12$REPLACE_WITH_BCRYPT_HASH', 'Менеджер склада', 'MANAGER'),
  ('customer@example.test', '$2a$12$REPLACE_WITH_BCRYPT_HASH', 'Учебный клиент', 'CUSTOMER')
ON CONFLICT (email) DO NOTHING;

-- Минимальный набор каталога для SQL-тестов. Полный каталог из 672 записей импортируется отдельно.
INSERT INTO perfumes (external_key, name, brand_id, release_year, gender, family, description, image_url)
SELECT v.external_key, v.name, b.id, v.release_year, v.gender, v.family, v.description, v.image_url
FROM (VALUES
  ('bleu-de-chanel', 'Bleu de Chanel', 'Chanel', 2010, 'MALE', 'Древесный ароматический', 'Свежий и элегантный аромат.', 'https://fimgs.net/mdimg/perfume/375x500.9099.jpg'),
  ('black-opium', 'Black Opium', 'Yves Saint Laurent', 2014, 'FEMALE', 'Восточный ванильный', 'Кофе, ваниль и цветочные ноты.', 'https://fimgs.net/mdimg/perfume/375x500.25324.jpg'),
  ('aventus', 'Aventus', 'Creed', 2010, 'UNISEX', 'Шипровый фруктовый', 'Ананас, берёза и дубовый мох.', 'https://fimgs.net/mdimg/perfume/375x500.9828.jpg'),
  ('tobacco-vanille', 'Tobacco Vanille', 'Tom Ford', 2007, 'UNISEX', 'Восточный пряный', 'Табак, ваниль и сухофрукты.', 'https://fimgs.net/mdimg/perfume/375x500.1825.jpg'),
  ('sauvage', 'Sauvage', 'Dior', 2015, 'MALE', 'Ароматический фужерный', 'Бергамот, перец и амброксан.', 'https://fimgs.net/mdimg/perfume/375x500.31861.jpg'),
  ('coco-mademoiselle', 'Coco Mademoiselle', 'Chanel', 2001, 'FEMALE', 'Шипровый цветочный', 'Цитрусы, роза, пачули и ветивер.', 'https://fimgs.net/mdimg/perfume/375x500.611.jpg'),
  ('baccarat-rouge-540', 'Baccarat Rouge 540', 'Maison Francis Kurkdjian', 2015, 'UNISEX', 'Древесный цветочный мускусный', 'Шафран, жасмин и амбровое дерево.', 'https://fimgs.net/mdimg/perfume/375x500.33519.jpg'),
  ('delina', 'Delina', 'Parfums de Marly', 2017, 'FEMALE', 'Цветочный фруктовый', 'Роза, личи и ревень.', 'https://fimgs.net/mdimg/perfume/375x500.43871.jpg'),
  ('santal-33', 'Santal 33', 'Le Labo', 2011, 'UNISEX', 'Древесный', 'Сандал, кардамон и кожа.', 'https://fimgs.net/mdimg/perfume/375x500.12201.jpg'),
  ('angels-share', 'Angels'' Share', 'Kilian', 2020, 'UNISEX', 'Восточный гурманский', 'Коньяк, корица и дубовая бочка.', 'https://fimgs.net/mdimg/perfume/375x500.62615.jpg')
) AS v(external_key, name, brand, release_year, gender, family, description, image_url)
JOIN brands b ON b.name = v.brand
ON CONFLICT (external_key) DO NOTHING;

INSERT INTO notes (name) VALUES
  ('Бергамот'), ('Ваниль'), ('Кофе'), ('Роза'), ('Пачули'), ('Кедр'), ('Сандал'), ('Табак'), ('Жасмин'), ('Амбра')
ON CONFLICT (name) DO NOTHING;
