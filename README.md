# D&D Platform

Вебплатформа для настільних рольових ігор: створення персонажів і листків персонажів.
Семестровий проєкт з дисципліни «Технології Back-end розробки».

Довгострокові плани: кастомні листки з власними характеристиками (наприклад, безумство, духовна сила), нові раси,
перегляд ігрових сесій із окремої гри.

## Лабораторна робота №1: Spring Security

Базовий CRUD, база даних під контролем Liquibase, простий UI та дві паралельні моделі автентифікації:
**OIDC (Keycloak)** для користувачів UI і **JWT** для прямих API-запитів.

### Технології

Java 21, Spring Boot 4.1, Spring Web, Spring Security (OAuth2 Client і Resource Server), Spring Data JPA (Hibernate),
Liquibase, MapStruct, Lombok, PostgreSQL 16, Keycloak 26, Docker Compose.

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
2. Підніміть інфраструктуру (Postgres і Keycloak з готовим realm `dnd`):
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

Схема бази створюється автоматично через Liquibase (`src/main/resources/db/changelog`).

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

## Архітектура безпеки

Два незалежні `SecurityFilterChain` (`security/SecurityConfig.java`):

- **jwtChain** (порядок 1): спрацьовує, коли є заголовок `Authorization: Bearer <token>`. Без сесії, токен перевіряється як
  JWT від Keycloak, ролі беруться з `realm_access.roles`.
- **uiChain** (порядок 2): усі інші запити. Вхід через OIDC (Keycloak), сесія, CSRF-токен у cookie. Для `/api/**` без
  автентифікації повертається `401`, а не редірект.

Ідентифікатор користувача в обох ланцюгах це `sub` з токена, тому власник персонажа збігається незалежно від способу входу.

## Відповідність критеріям

| Критерій | Де реалізовано і як перевірити |
|---|---|
| 1. CRUD (Controller, Service, Repository, Entity, DTO, MapStruct) | пакети `character`, `reference.race`, `reference.characterclass`; мапери `*Mapper` (MapStruct) |
| 2. Схема під міграціями | `src/main/resources/db/changelog`, `ddl-auto: validate`; чистий старт: `docker compose down -v` і запуск |
| 3. Базовий UI | `src/main/resources/static/index.html`, відкрити http://localhost:8080/ |
| 4. OIDC для UI | `uiChain`; відкрити http://localhost:8080/, вхід через Keycloak, повернення із сесією; `GET /me` показує `OAuth2AuthenticationToken` |
| 5. JWT для API | `jwtChain`; запит із `Authorization: Bearer <token>`, `GET /me` показує `JwtAuthenticationToken` |
| 6. Правило в `SecurityFilterChain` | `applyAccessRules`: запис у `/api/races`, `/api/classes`, `/api/items` лише для ADMIN, інакше `403` |
| 7. `@PreAuthorize` | `CharacterService.update/delete`: власник або ADMIN (`CharacterSecurity.isOwner`), інакше `403` |
| 8. Колекція API-запитів | `postman/dnd-lab1.postman_collection.json` |

### Postman

1. Import → `postman/dnd-lab1.postman_collection.json`.
2. Run collection. Токени для `user1`, `user2`, `admin1` отримуються автоматично.
3. Усі 20 запитів мають перевірки очікуваних кодів відповіді (200, 201, 204, 400, 401, 403, 404).

Паролі в колекції це змінні `password_user1`, `password_user2`, `password_admin1`.

## Структура проєкту

```
src/main/java/com/yourteam/dnd
 ├─ character/          сутність, репозиторій, DTO, мапер, сервіс, контролер, перевірка власника
 ├─ reference/
 │   ├─ race/           довідник рас
 │   └─ characterclass/ довідник класів
 └─ security/           SecurityConfig, CurrentUser, MeController
src/main/resources
 ├─ db/changelog/       Liquibase (схема та початкові дані)
 └─ static/index.html   UI
keycloak/dnd-realm.json  імпорт realm
postman/                 колекція запитів
docker-compose.yml       Postgres і Keycloak
```

## Типові проблеми

- **Застосунок не підключається до бази:** перевірте, що `docker compose ps` показує обидва контейнери, а порт Postgres
  `5433`.
- **Помилка `Invalid credentials` після входу:** секрет `KEYCLOAK_CLIENT_SECRET` у `.env` має збігатися із секретом клієнта
  `dnd-web` (`dnd-web-dev-secret`). Після зміни `.env` перезапустіть застосунок.
- **Запити з токеном повертають `401`:** токен живе обмежений час, отримайте новий.
