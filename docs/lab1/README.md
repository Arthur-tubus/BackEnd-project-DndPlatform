# Лабораторна №1: Spring Security

**Тема:** базовий CRUD, база даних під контролем міграцій, простий UI та подвійна автентифікація:
OIDC (Keycloak) для UI і JWT для прямих API-запитів.

## Що зроблено

- Предметна область: платформа для D&D (персонажі, раси, класи).
- CRUD для персонажів, рас і класів у шарах `Controller → Service → Repository → Entity` з DTO та MapStruct.
- Схема БД створюється Liquibase при старті на чистій базі, `ddl-auto: validate`.
- Простий UI на JavaScript (`src/main/resources/static/index.html`).
- Два паралельні `SecurityFilterChain` і два способи обмеження доступу.
- Колекція Postman із перевірками.
- Keycloak realm з автоімпортом при старті Docker.

## Архітектура безпеки

Клас `security/SecurityConfig.java` містить два незалежні ланцюги:

- **`jwtChain`** (порядок 1): спрацьовує, коли є заголовок `Authorization: Bearer <token>`. Без сесії, токен
  перевіряється як JWT від Keycloak, ролі беруться з `realm_access.roles` і перетворюються на `ROLE_USER`, `ROLE_ADMIN`.
- **`uiChain`** (порядок 2): усі інші запити. Вхід через OIDC (Keycloak), сесія, CSRF-токен у cookie, вихід через Keycloak.
  Для `/api/**` без автентифікації повертається `401`, а не редірект.

Ідентифікатор користувача в обох ланцюгах це `sub` із токена, тому власник персонажа збігається незалежно від способу входу.
Допоміжні ендпоінти: `GET /me` (хто я і які ролі), `GET /csrf` (токен для запитів зі сторінки).

## Відповідність критеріям

| Критерій | Де реалізовано і як перевірити |
|---|---|
| 1. CRUD (Controller, Service, Repository, Entity, DTO, MapStruct) | пакети `character`, `reference.race`, `reference.characterclass`; мапери `*Mapper` (MapStruct) |
| 2. Схема під міграціями | `src/main/resources/db/changelog`; чистий старт: `docker compose down -v` і запуск |
| 3. Базовий UI | `static/index.html`, відкрити http://localhost:8080/ |
| 4. OIDC для UI | `uiChain`; відкрити http://localhost:8080/, вхід через Keycloak; `GET /me` показує `OAuth2AuthenticationToken` |
| 5. JWT для API | `jwtChain`; запит із `Authorization: Bearer <token>`, `GET /me` показує `JwtAuthenticationToken` |
| 6. Правило в `SecurityFilterChain` | `applyAccessRules`: запис у `/api/races`, `/api/classes`, `/api/items` лише для ADMIN, інакше `403` |
| 7. `@PreAuthorize` | `CharacterService.update/delete`: власник або ADMIN (`CharacterSecurity.isOwner`), інакше `403` |
| 8. Колекція API-запитів | `postman/dnd-lab1.postman_collection.json` |

## База даних

Таблиці: `race`, `character_class`, `item`, `dnd_character`, `character_item`. Початкові дані (кілька рас, класів і
предметів) додає Liquibase. Для `item` і `character_item` схему підготовлено, а API для предметів і інвентаря
заплановано на наступні лабораторні.

## Postman

1. Import → `postman/dnd-lab1.postman_collection.json`.
2. Run collection. Токени для `user1`, `user2`, `admin1` отримуються автоматично.

| Папка | Що показує | Очікувані коди |
|---|---|---|
| 1. JWT | токен із Keycloak, `/me` через Bearer, запит без токена | 200, 200, 401 |
| 2. Довідники | читання рас і класів | 200 |
| 3. SecurityFilterChain | USER не створює расу, ADMIN створює й видаляє | 403, 201, 403, 204 |
| 4. CRUD персонажів | створення, читання, список, оновлення, валідація, видалення | 201, 200, 200, 200, 400, 204, 404 |
| 5. `@PreAuthorize` | `user2` не змінює й не видаляє чужого, ADMIN видаляє | 201, 403, 403, 204 |

Паролі в колекції це змінні `password_user1`, `password_user2`, `password_admin1`.

## Як перевірити

1. `docker compose up -d`, потім `./mvnw spring-boot:run`.
2. Браузер: http://localhost:8080/, вхід `user1` / `123`, створити, змінити й видалити персонажа. Вхід `admin1` додає блок
   «Довідники».
3. Postman: Run collection, усі запити зелені.
