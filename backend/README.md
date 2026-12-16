# Maison Parfums — backend

REST backend учебного проекта Maison Parfums. Описаны следующие функции: каталог, авторизация (JWT), отзывы, избранное, ценовые предложения, склад (поставки, партии, FEFO) и заказы.

## Стек

Были использованы: Java 21, Spring Boot 3 (Web, Data JPA, Security), PostgreSQL, Flyway, JWT (jjwt), Bean Validation, springdoc-openapi (Swagger UI), JUnit 5 + MockMvc, Maven.

## Структура

```
src/main/java/ru/maisonparfums
├── config        # Security, JWT, CORS, OpenAPI
├── auth          # регистрация и вход
├── user          # профиль
├── perfume       # каталог, фильтрация, рекомендации
├── inventory     # поставки, партии, остатки, FEFO
├── order         # заказы и списание
├── offer         # ценовые предложения
├── review        # отзывы
├── favorite      # избранное
└── common        # ошибки, пагинация, общий ответ

database/schema.sql           — эталонная схема БД
src/main/resources/db/migration — миграции Flyway (соответствуют schema.sql)
```

## Запуск

### Быстрый запуск через Docker Compose

После запуска Docker Desktop из этой папки:

```bash
docker compose up --build
```

PostgreSQL будет доступен на `localhost:5432`, backend — на `localhost:8080`.
Flyway автоматически создаст схему, каталог из 675 ароматов, 672 полных профиля из исходного сайта и учебную поставку по 10 единиц в миграциях `V1`–`V7`.

Остановка контейнеров:

```bash
docker compose down
```

Для полного удаления локальных данных PostgreSQL:

```bash
docker compose down -v
```

```bash
cp .env.example .env          # заполнить значения
./mvnw clean test             # прогон обязательных API-проверок (MockMvc, H2)
./mvnw spring-boot:run        # запуск приложения (PostgreSQL)
```

Переменные окружения (значения по умолчанию для локальной разработки):

```env
DB_URL=jdbc:postgresql://localhost:5432/maison_parfums
DB_USERNAME=maison_app
DB_PASSWORD=change-me
JWT_SECRET=change-me-to-a-long-random-secret
FRONTEND_ORIGIN=http://localhost:5173
```

После запуска:

- API: `http://localhost:8080/api/v1/...`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`

Демо-доступ (из миграции `V2__seed.sql`): менеджер `manager@maison.test` / `manager123`.

## Тесты

`src/test/java/ru/maisonparfums/ApiTests.java` — 12 обязательных API-проверок из ТЗ (раздел 15): регистрация, дубль email, вход, неверный пароль, каталог, поиск, 404 аромата, заказ при достаточном остатке, отказ при недостатке, FEFO на двух партиях, запрет менеджерского метода для CUSTOMER, избранное (добавить/удалить).

Тестовый профиль H2 запускает миграции до `V2`: проверки API используют небольшой исходный набор и не зависят от PostgreSQL-специфичных массовых миграций `V3`–`V7`. Полные миграции проверяются при запуске PostgreSQL.
