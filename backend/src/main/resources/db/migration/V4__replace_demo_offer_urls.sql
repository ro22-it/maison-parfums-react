-- Учебные предложения направляют пользователя на официальные витрины магазинов.
-- Точные карточки товаров обновляются менеджером через POST /api/v1/offers.
UPDATE offers SET product_url = CASE store_id
    WHEN 1 THEN 'https://www.letu.ru/'
    WHEN 2 THEN 'https://goldapple.ru/'
    WHEN 3 THEN 'https://rivegauche.ru/'
END
WHERE product_url LIKE 'https://example.test/%';
