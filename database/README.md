# Инициализация базы Maison Parfums

## Порядок применения

```bash
createdb maison_parfums
psql -d maison_parfums -f database/schema.sql
psql -d maison_parfums -f database/seed.sql
psql -d maison_parfums -f database/catalog_seed.sql
psql -d maison_parfums -f database/inventory_seed.sql
```

`seed.sql` содержит небольшой набор для быстрых проверок. `catalog_seed.sql` содержит полный каталог из 672 ароматов, 84 бренда, 436 нот и связи ароматов с нотами. `inventory_seed.sql` добавляет 3 учебные поставки, 20 позиций и складские партии для проверки FEFO.

## Важное ограничение

`catalog_seed.sql` заполняет каталог, но не создаёт складские партии для всех ароматов. Партии должны поступать через `deliveries` и `stock_batches`, чтобы остатки были связаны с реальными поставками и сроками годности. До создания партий товары будут корректно отображаться как отсутствующие на складе.

## Повторный запуск

Все вставки используют `ON CONFLICT`, поэтому скрипты можно запускать повторно без дублирования каталога.
