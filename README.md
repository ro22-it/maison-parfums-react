# Maison Parfums

Интернет-магазин оригинальной парфюмерии, разработанный в рамках производственной практики.

![Главная страница Maison Parfums](docs/screenshots/home.jpg)

<details>
<summary>Интерфейс</summary>

### Подбор духов и каталог

![Фильтры и каталог ароматов по популярности](docs/screenshots/catalog.jpg)

### Карточка аромата

![Страница Lalique Encre Noire](docs/screenshots/product.jpg)

### Сравнение цен

![Предложения магазинов для флаконов 50 и 100 мл](docs/screenshots/prices.jpg)

### Управление складом

![Остатки, партии и сроки годности](docs/screenshots/stock.jpg)

### Мобильная версия

<img src="docs/screenshots/mobile.jpg" width="320" alt="Каталог на экране телефона">

</details>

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
