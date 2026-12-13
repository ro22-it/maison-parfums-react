# Резервное копирование и восстановление

## Backup

```bash
pg_dump --format=custom --file=maison_parfums.dump maison_parfums
```

В рабочем проекте файл дампа не коммитится в Git. Для отчёта достаточно приложить команду и результат выполнения.

## Restore в отдельную базу

```bash
createdb maison_parfums_restore
pg_restore --dbname=maison_parfums_restore --clean --if-exists maison_parfums.dump
```

## Проверка

```sql
SELECT COUNT(*) FROM perfumes;
SELECT COUNT(*) FROM stock_batches;
SELECT COUNT(*) FROM orders;
```

Результаты в восстановленной базе должны совпадать с исходной базой. Пароли, ключи и реальные персональные данные в дамп для учебной сдачи не включаются.
