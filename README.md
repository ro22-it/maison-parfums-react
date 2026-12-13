# Maison Parfums

Интернет-магазин парфюмерии, разработанный в рамках производственной практики.

## Стек

- Frontend — React, TypeScript, Vite
- Backend — Java, Spring Boot
- База данных — PostgreSQL
- Docker

## Возможности

- Каталог ароматов с поиском и фильтрами
- Регистрация и авторизация
- Избранное и сравнение ароматов
- Оформление заказов
- Сравнение цен в магазинах
- Учёт поставок, остатков и сроков годности

## Запуск

Для запуска нужны Docker и Node.js.

```bash
bash scripts/start-backend.sh
cd frontend
cp -n .env.example .env.local
npm install
npm run dev
```

Сайт откроется по адресу [localhost:5173](http://localhost:5173).

[Настройка и тестирование](docs/local-development.md)
