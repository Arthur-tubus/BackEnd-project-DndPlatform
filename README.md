# D&D Platform

Вебплатформа для настільних рольових ігор: створення персонажів і листків персонажів.
Семестровий проєкт з дисципліни «Технології Back-end розробки».

Довгострокові плани: кастомні листки з власними характеристиками (наприклад, безумство, духовна сила), можливість
вимикати окремі характеристики, нові раси, перегляд ігрових сесій із окремої гри.

## Лабораторні роботи

| № | Тема | Опис |
|---|---|---|
| 1 | Spring Security: OIDC + JWT, CRUD, Liquibase | [docs/lab1](docs/lab1/README.md) |
| 2 | Unit-тестування (Mockito, JaCoCo) | [docs/lab2](docs/lab2/README.md) |
| 3 | Власні анотації: constraint, композитна, резолвер аргументів | [docs/lab3](docs/lab3/README.md) |
| 4 | AOP: три анотації та три аспекти, self-invocation | [docs/lab4](docs/lab4/README.md) |
| 5 | Асинхронна обробка: `@Async`, `CompletableFuture`, тайм-аути, переповнення пулу | [docs/lab5](docs/lab5/README.md) |
| 6 | Quartz Scheduler: JDBC job store, розклад у БД, Liquibase | [docs/lab6](docs/lab6/README.md) |

## Технології

Java 21, Spring Boot 4.1, Spring Web, Spring Security (OAuth2 Client і Resource Server), Spring Data JPA (Hibernate),
Spring AOP (AspectJ), Quartz, Liquibase, MapStruct, Lombok, PostgreSQL 16, Keycloak 26, Docker Compose, JUnit 5, Mockito,
AssertJ, JaCoCo.

## Запуск

Потрібно: Docker Desktop, JDK 21 або новіший. Maven встановлювати не треба (використовується `mvnw`).

1. Створіть файл `.env` у корені (приклад у `.env.example`):
   ```
   DB_NAME=dnd
   DB_USER=dnd
   DB_PASSWORD=dnd_password
   KC_ADMIN=admin
   KC_ADMIN_PASSWORD=admin
   KEYCLOAK_CLIENT_SECRET=dnd-web-dev-secret
   ```
2. Підніміть інфраструктуру (PostgreSQL і Keycloak з готовим realm `dnd`):
   ```
   docker compose up -d
   ```
   Keycloak стартує повільно (до 1-2 хвилин). Дочекайтеся, поки http://localhost:8081 відкриється.
3. Запустіть застосунок із кореня репозиторію:
   ```
   ./mvnw spring-boot:run
   ```
   У Windows PowerShell: `.\mvnw spring-boot:run`.
4. Відкрийте http://localhost:8080/. Вас перекине на вхід Keycloak.

Схема бази (зокрема таблиці Quartz) створюється автоматично через Liquibase (`src/main/resources/db/changelog`).

| Сервіс | Адреса |
|---|---|
| Застосунок | http://localhost:8080 |
| Keycloak (адмін-консоль: admin / admin) | http://localhost:8081 |
| PostgreSQL (з хоста) | localhost:5433 |

### Тестові користувачі (realm `dnd`)

| Логін | Ролі | Пароль |
|---|---|---|
| `user1` | USER | `123` |
| `user2` | USER | `123` |
| `admin1` | ADMIN, USER | `123` |

Це локальні тестові облікові записи й dev-секрет клієнта. У реальному середовищі так робити не можна.

Realm імпортується автоматично з `keycloak/dnd-realm.json` при першому старті Keycloak. Щоб скинути все до початкового
стану: `docker compose down -v`, потім `docker compose up -d`.

## Тести та покриття

```
./mvnw verify
```

Запускає всі тести (184 на момент лабораторної №6) і перевіряє, що покриття рядків не нижче 60%. Звіт JaCoCo:
`target/site/jacoco/index.html`. Тести не потребують Docker, бази даних чи Keycloak.

## Postman

Колекція `postman/dnd-lab1.postman_collection.json`: 20 запитів з перевірками. Токени для `user1`, `user2`, `admin1`
отримуються автоматично. Докладніше в [docs/lab1](docs/lab1/README.md).

## Структура проєкту

```
src/main/java/com/yourteam/dnd
 ├─ character/            персонажі: сутність, репозиторій, DTO, мапер, сервіс, контролер
 │   └─ validation/       власне правило валідації @ValidStatBalance (лаба 3)
 ├─ reference/
 │   ├─ race/             довідник рас
 │   └─ characterclass/   довідник класів
 ├─ security/             SecurityConfig, MeController, перевірка власника (лаба 1)
 ├─ web/                  @PostCreated, @CurrentUserId, резолвер аргументів, ApiExceptionHandler (лаба 3)
 ├─ aop/                  @RateLimited, @RetryOnFailure, @Audited та їхні аспекти (лаба 4)
 ├─ async/                пул потоків, @Async-сервіси, експорт персонажа (лаба 5)
 ├─ reporting/            звіти про персонажів: сутність, репозиторій, сервіс (лаба 6)
 └─ scheduling/           Quartz: завдання, тригери, конфігурація (лаба 6)
src/main/resources
 ├─ db/changelog/         Liquibase (схема, початкові дані, схема Quartz)
 └─ static/index.html     UI
src/test/java             unit-тести (дзеркальна структура пакетів)
keycloak/dnd-realm.json   імпорт realm
postman/                  колекція запитів
docs/                     описи лабораторних робіт
docker-compose.yml        PostgreSQL і Keycloak
```

## Типові проблеми

- **Застосунок не підключається до бази:** перевірте, що `docker compose ps` показує обидва контейнери, а порт PostgreSQL
  `5433`.
- **Помилка `Invalid credentials` після входу:** секрет `KEYCLOAK_CLIENT_SECRET` у `.env` має збігатися із секретом клієнта
  `dnd-web` (`dnd-web-dev-secret`). Після зміни `.env` перезапустіть застосунок.
- **Запити з токеном повертають `401`:** токен живе обмежений час, отримайте новий.
