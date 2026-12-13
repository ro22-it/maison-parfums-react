-- Демонстрационные справочные данные для локальной разработки.
INSERT INTO notes (name) VALUES
    ('бергамот'), ('кедр'), ('сандал'), ('ваниль'), ('амбра'),
    ('жасмин'), ('роза'), ('ветивер'), ('мускус'), ('ладан');

INSERT INTO perfumes (external_key, name, brand, "year", gender, family, image_url, description) VALUES
    ('bleu-de-chanel', 'Bleu de Chanel', 'Chanel', 2010, 'MALE', 'Древесный ароматический',
     'https://example.test/images/bleu-de-chanel.jpg', 'Классический мужской аромат.'),
    ('miss-dior', 'Miss Dior', 'Dior', 2012, 'FEMALE', 'Шипровый цветочный',
     'https://example.test/images/miss-dior.jpg', 'Цветочный женский аромат.'),
    ('sauvage', 'Sauvage', 'Dior', 2015, 'MALE', 'Фужерный',
     'https://example.test/images/sauvage.jpg', 'Свежий и пряный.'),
    ('black-opium', 'Black Opium', 'Yves Saint Laurent', 2014, 'FEMALE', 'Ориентальный гурманский',
     'https://example.test/images/black-opium.jpg', 'Кофе, ваниль и белые цветы.'),
    ('aqua-di-gio', 'Acqua di Gio', 'Giorgio Armani', 1996, 'MALE', 'Морской ароматический',
     'https://example.test/images/aqua-di-gio.jpg', 'Морская свежесть.'),
    ('libre', 'Libre', 'Yves Saint Laurent', 2019, 'FEMALE', 'Фужерный цветочный',
     'https://example.test/images/libre.jpg', 'Лаванда и апельсиновый цвет.'),
    ('oud-wood', 'Oud Wood', 'Tom Ford', 2007, 'UNISEX', 'Древесный ориентальный',
     'https://example.test/images/oud-wood.jpg', 'Уд, палисандр и кардамон.'),
    ('portrait-of-a-lady', 'Portrait of a Lady', 'Frederic Malle', 2010, 'FEMALE', 'Ориентальный цветочный',
     'https://example.test/images/portrait-of-a-lady.jpg', 'Роза и пачули.'),
    ('aventus', 'Aventus', 'Creed', 2010, 'MALE', 'Шипровый фруктовый',
     'https://example.test/images/aventus.jpg', 'Ананас и берёзовая смола.'),
    ('ganymede', 'Ganymede', 'Marc-Antoine Barrois', 2019, 'UNISEX', 'Древесный минеральный',
     'https://example.test/images/ganymede.jpg', 'Минеральные ноты и кожа.');

INSERT INTO perfume_notes (perfume_id, note_id)
SELECT p.id, n.id
FROM perfumes p
JOIN notes n ON n.name IN ('бергамот', 'кедр', 'сандал', 'ваниль', 'амбра')
WHERE p.external_key IN ('bleu-de-chanel', 'sauvage', 'aventus');

INSERT INTO perfume_notes (perfume_id, note_id)
SELECT p.id, n.id
FROM perfumes p
JOIN notes n ON n.name IN ('жасмин', 'роза', 'ваниль', 'мускус')
WHERE p.external_key IN ('miss-dior', 'black-opium', 'libre', 'portrait-of-a-lady');

INSERT INTO perfume_notes (perfume_id, note_id)
SELECT p.id, n.id
FROM perfumes p
JOIN notes n ON n.name IN ('ветивер', 'ладан', 'сандал', 'амбра')
WHERE p.external_key IN ('aqua-di-gio', 'oud-wood', 'ganymede');

INSERT INTO stores (name, website_url) VALUES
    ('Летуаль', 'https://www.letu.ru'),
    ('Золотое яблоко', 'https://goldapple.ru'),
    ('Рив Гош', 'https://rivegauche.ru');

INSERT INTO offers (perfume_id, store_id, volume_ml, price, currency, product_url, checked_at) VALUES
    (1, 1, 100, 12990.00, 'RUB', 'https://example.test/product/bleu', CURRENT_TIMESTAMP),
    (1, 2, 50, 8990.00, 'RUB', 'https://example.test/product/bleu-50', CURRENT_TIMESTAMP),
    (2, 3, 100, 11490.00, 'RUB', 'https://example.test/product/miss-dior', CURRENT_TIMESTAMP),
    (3, 1, 100, 11990.00, 'RUB', 'https://example.test/product/sauvage', CURRENT_TIMESTAMP),
    (4, 2, 90, 9990.00, 'RUB', 'https://example.test/product/black-opium', CURRENT_TIMESTAMP),
    (5, 3, 100, 9490.00, 'RUB', 'https://example.test/product/aqua-di-gio', CURRENT_TIMESTAMP),
    (7, 1, 50, 24990.00, 'RUB', 'https://example.test/product/oud-wood', CURRENT_TIMESTAMP),
    (9, 2, 100, 32990.00, 'RUB', 'https://example.test/product/aventus', CURRENT_TIMESTAMP);

INSERT INTO suppliers (name) VALUES
    ('ООО «Парфюм Логистик»'),
    ('ИП «Аромат Импорт»');

-- Менеджер для локальной демонстрации (пароль: manager123).
INSERT INTO users (email, password_hash, display_name, role) VALUES
    ('manager@maison.test', '$2a$10$OBsexl02yPnwsOui/HM3ouv977FNi/8U5ZsKCPbEs.N4iE9I6nnki', 'Менеджер склада', 'MANAGER');
