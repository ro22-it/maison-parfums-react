# Maison Parfums — React

Клиент на React и TypeScript. Каталог, профили, цены, аккаунты и складские данные загружаются из Java API; локальной копии товаров в приложении нет.

Для локального запуска сначала поднимите backend по инструкции в [корневом README](../README.md), затем:

```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev -- --host 127.0.0.1
```

Адрес API задаётся через `VITE_API_URL` в `.env.local` (пример — `.env.example`). Проверки: `npm run build` и `npm run lint`.
