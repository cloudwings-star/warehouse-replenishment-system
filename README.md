# Курсова робота: Інформаційна система поповнення складських запасів

**Студент:** Козачок Максим Віталійович **Група:** 202-ТН **Варіант:** №11

## Технології

* Java 21, Maven
* JavaFX (десктопний клієнт)
* Jakarta Servlet API 6.0, вбудований HTTP-сервер (JDK `HttpServer`)
* MySQL 8, JDBC (та резервний режим `InMemoryWarehouseDao`)
* Jackson (JSON-серіалізація)
* JUnit 5

## Структура

* `src/main/java/ua/nupp/k202/server/` — серверна частина (`ServerMain`, `WarehouseHttpServer`, `ReplenishmentServlet`).
* `src/main/java/ua/nupp/k202/service/` — бізнес-логіка (`WarehouseService`, `IntegralIndexCalculator`, валідація).
* `src/main/java/ua/nupp/k202/dao/` — шар доступу до даних (`JdbcWarehouseDao` для MySQL та `InMemoryWarehouseDao` для роботи в пам'яті).
* `src/main/java/ua/nupp/k202/model/` — моделі предметної області (товари, постачальники, запаси, замовлення поповнення).
* `src/main/java/ua/nupp/k202/client/` — клієнтський застосунок на JavaFX (`WarehouseApp`, `ApiClient`, фоновий CSV-імпорт).
* `src/test/` — модульні тести JUnit 5.
* `sql/schema_and_seed.sql` — SQL-скрипт створення бази даних `warehouse_replenishment_db` та початкових даних.
* `data/` — приклади CSV-файлів для імпорту запасів.

## Інструкція запуску

### Варіант 1: Запуск із базою даних MySQL
1. Створіть базу даних та таблиці, виконавши скрипт `sql/schema_and_seed.sql` у MySQL.
2. За потреби задайте змінні середовища для підключення до БД (за замовчуванням використовується `jdbc:mysql://localhost:3306/warehouse_replenishment_db`, користувач `root`):
   * `DB_URL` — рядок підключення JDBC;
   * `DB_USER` — ім'я користувача MySQL;
   * `DB_PASSWORD` — пароль користувача MySQL;
   * `SERVER_PORT` — порт HTTP-сервера (за замовчуванням `8080`).
3. Зберіть проєкт: `mvn clean compile`.
4. Запустіть серверний клас `ua.nupp.k202.server.ServerMain`.
5. Запустіть JavaFX-клієнт: `mvn javafx:run`.

### Варіант 2: Локальний запуск без встановленої MySQL (In-Memory режим)
1. Задайте змінну середовища `USE_IN_MEMORY_DAO=true` для конфігурації запуску `ServerMain`.
2. Запустіть `ua.nupp.k202.server.ServerMain` (сервер підніметься на порту `8080` зі сховищем у пам'яті).
3. Запустіть JavaFX-клієнт: `mvn javafx:run`.

## Тестування

Запуск модульних тестів: `mvn test`.