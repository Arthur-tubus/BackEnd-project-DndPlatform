# Лабораторна №6: Quartz Scheduler

**Тема:** регулярні завдання виконуються за розкладом, який зберігається в базі даних і переживає перезапуск застосунку.

## Що зроблено

- Quartz працює з **JDBC job store** (PostgreSQL), розклад зберігається в таблицях `QRTZ_*`.
- Схему Quartz створює й веде **Liquibase**, а Spring Boot налаштовано її не створювати (`initialize-schema: never`).
- Два завдання (`Job`) і три тригери, усі `JobDetail` та `Trigger` оголошені в одному класі `QuartzConfig` (`@Configuration`).
- Параметри передаються через `JobDataMap`: завдання має значення за замовчуванням, тригери можуть їх перевизначати.
- Логіка завдань ідемпотентна, для збоїв обрано явні стратегії.

| Завдання | Що робить | Тригери |
|---|---|---|
| `reports.characterReport` | формує звіт про нових персонажів за період і зберігає його в таблиці `character_report` | `reports.dailyReport` (щодня о 03:00), `reports.weeklyReport` (понеділок о 03:30) |
| `maintenance.reportCleanup` | видаляє застарілі звіти | `maintenance.nightlyCleanup` (щодня о 04:00) |

Усі cron-тригери мають явний часовий пояс `Europe/Kyiv`.

## Конфігурація

`application.yml`:

```yaml
spring:
  quartz:
    job-store-type: jdbc
    jdbc:
      initialize-schema: never
    overwrite-existing-jobs: true
    properties:
      org.quartz.scheduler.instanceName: dnd-scheduler
      org.quartz.threadPool.threadCount: "5"
      org.quartz.jobStore.driverDelegateClass: org.quartz.impl.jdbcjobstore.PostgreSQLDelegate
      org.quartz.jobStore.tablePrefix: QRTZ_
      org.quartz.jobStore.isClustered: "false"
```

`overwrite-existing-jobs: true` робить код джерелом правди: при кожному старті збережені завдання й тригери оновлюються з коду
за тими самими ключами, тому розклад не дублюється й не скасовується непомітно.

## База даних (Liquibase)

| Changeset | Файл | Що створює |
|---|---|---|
| `009-quartz-schema` | `changes/003-quartz-schema.yaml` + `quartz-tables-postgres.sql` | 11 таблиць `QRTZ_*` й індекси (офіційна схема Quartz для PostgreSQL), із відкатом |
| `010-create-character-report` | `changes/004-character-report.yaml` | таблиця `character_report` з унікальним обмеженням за (`report_type`, `period_end`) |

Поки Spring Boot налаштований не створювати схему, власником таблиць `QRTZ_*` лишається Liquibase.

## Параметри через `JobDataMap`

| Завдання | Ключ | За замовчуванням (завдання) | Перевизначення тригером |
|---|---|---|---|
| `characterReport` | `reportType` | `DAILY` | `weeklyReport`: `WEEKLY` |
| `characterReport` | `windowDays` | `1` | `weeklyReport`: `7` |
| `characterReport` | `includeTopClass` | `true` | не перевизначається |
| `reportCleanup` | `retentionDays` | `90` | не перевизначається |

Quartz об'єднує дані так, що значення тригера мають пріоритет, а ключі, яких у тригері немає, зберігають значення завдання.
Хибна або відсутня назва ключа дає явну помилку `JobExecutionException` з назвою ключа, а не тихе значення за замовчуванням.

## Легкі завдання

Завдання лише зчитують параметри й роблять один виклик `CharacterReportService`. Уся бізнес-логіка й межа транзакції
(`@Transactional`) знаходяться в методах сервісу.

## Ідемпотентність і збої

- **Звіт:** якщо звіт цього типу за сьогодні вже є, сервіс повертає його без змін, а унікальне обмеження в БД страхує від
  дубля. Повторний запуск одразу після першого нічого не змінює.
- **Очищення:** повторний запуск не знайде нових застарілих записів і нічого не змінить.
- **Стратегія збою звіту:** повторний запуск одразу, не більше 3 разів (`getRefireCount`), далі помилка фіксується, і завдання
  чекає наступного розкладу. Нескінченного циклу немає.
- **Стратегія збою очищення:** помилка фіксується в лозі, повторів немає, завдання чекає наступного запуску.
- Завдання мають `requestRecovery(true)`: після аварійної зупинки запуск повториться, що безпечно завдяки ідемпотентності.

## Паралельність, misfire, часовий пояс

- Обидва завдання мають `@DisallowConcurrentExecution`: наступний запуск чекає завершення попереднього.
- Misfire: звіти виконуються один раз одразу (`FireAndProceed`, бо ідемпотентні), очищення пропускається (`DoNothing`).
- Часовий пояс кожного cron-тригера задано явно (`Europe/Kyiv`), тож розклад не залежить від поясу сервера.

## Відповідність сценаріям

| Сценарій | Де перевіряється |
|---|---|
| Завдання й тригери в одному `@Configuration`, `JobKey`, явні назви й групи | `QuartzConfigTest` |
| Значення тригера мають пріоритет, інші ключі лишаються за замовчуванням | `QuartzConfigTest` (об'єднання робить справжній `JobExecutionContextImpl`), `CharacterReportJobTest` |
| Завдання легкі: параметри плюс один виклик сервісу | `CharacterReportJobTest`, `ReportCleanupJobTest` |
| Явна помилка при хибних параметрах | `JobParamsTest`, `CharacterReportJobTest`, `ReportCleanupJobTest` |
| `@DisallowConcurrentExecution` | тести завдань і `QuartzConfigTest` |
| Явна misfire-інструкція | `QuartzConfigTest` |
| Часовий пояс cron | `QuartzConfigTest`: ідентифікатор `Europe/Kyiv`, а 03:00 за Києвом дає 01:00 UTC взимку й 00:00 UTC влітку |
| Повторний запуск безпечний | `CharacterReportServiceTest` (другий запуск нічого не змінює, `save` викликано один раз) |
| Невдале виконання без нескінченного циклу | `CharacterReportJobTest` (рівно 1 + 3 спроби), `ReportCleanupJobTest` |
| Розклад у БД, `QRTZ_*` створює Liquibase, `initialize-schema: never` | `QuartzScheduleStorageTest` |

Усі тести працюють без Spring-контексту, бази й планувальника.

## Додаткові ендпоінти адміністратора

Лише для ролі ADMIN, потрібні для зручної демонстрації:

- `GET /api/admin/reports`: список згенерованих звітів;
- `POST /api/admin/jobs/{група}/{назва}/run`: запустити завдання одразу, не чекаючи розкладу.

## Як перевірити

```
./mvnw verify
```

Вручну на запущеному застосунку (`docker compose up -d`, потім `./mvnw spring-boot:run`):

1. Збережений розклад у БД:
   ```
   docker exec -it dnd-postgres psql -U dnd -d dnd -c "select trigger_group, trigger_name, trigger_state, to_timestamp(next_fire_time/1000) as next_fire from qrtz_triggers order by 1,2;"
   ```
   Очікуються три тригери: `reports/dailyReport`, `reports/weeklyReport`, `maintenance/nightlyCleanup`. Після перезапуску
   застосунку їх знову три, без дублів.
2. Запуск завдання вручну (токен `admin1`) двічі поспіль, потім `GET /api/admin/reports`: у консолі перший запуск пише
   «Звіт … створено», другий «… уже існує», у списку один звіт за сьогодні.

## Обмеження

- Ідемпотентність підтверджено unit-тестом на репозиторії, який пам'ятає збережене, а не інтеграційним тестом із реальною БД
  (для цього потрібен Testcontainers).
- Дата звіту береться за UTC.
