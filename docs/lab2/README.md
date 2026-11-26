# Лабораторна №2: Unit-тестування

**Тема:** покрити наявну бізнес-логіку unit-тестами (мінімум 60% покриття), довести, що тести справді перевіряють логіку.

## Що зроблено

Unit-тести без Spring-контексту, бази даних і мережі: залежності замінено моками (`@Mock`, `@InjectMocks`), перевірки
побудовано за принципом Arrange-Act-Assert, назви тестів мають вигляд `метод_сценарій_результат`.

| Клас, що тестується | Тестовий клас |
|---|---|
| `CharacterService` | `CharacterServiceTest` |
| `RaceService` | `RaceServiceTest` |
| `CharacterClassService` | `CharacterClassServiceTest` |
| `CharacterSecurity` | `CharacterSecurityTest` |
| контролери персонажів, рас і класів | `CharacterControllerTest`, `RaceControllerTest`, `CharacterClassControllerTest` |
| `MeController` | `MeControllerTest` |
| мапінг ролей Keycloak у `SecurityConfig` | `SecurityConfigTest` |

Для кожного публічного методу сервісів є тест звичайного сценарію і тест помилки або граничного випадку: відсутній запис
(`404`), невідома раса чи клас (`400`), порожній список, відмова репозиторію.

## Відповідність критеріям

| Критерій | Як виконано |
|---|---|
| AC1. Звичайний сценарій, реальне твердження | у кожного методу сервісів є тест із перевіркою результату (`assertThat`) |
| AC2. Невалідні дані, граничні значення, відмови | тести на `404`, `400`, порожній результат, виняток репозиторію |
| AC3. Залежності замоковані, без Spring-контексту | `@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks`; `@SpringBootTest` не використовується |
| AC4. Тест падає на зламаній логіці | докази (скриншоти) у `docs/lab2/` |
| AC5. Без БД, мережі, файлів, `Thread.sleep`, залежності від порядку | жодного звернення до зовнішніх систем; стан між тестами не ділиться |
| AC6. Назви й структура | `метод_сценарій_результат`, блоки Arrange / Act / Assert |
| AC7. `verify` і `ArgumentCaptor` | перевірка викликів `save`, `delete`, `mapper.update` і переданих аргументів |
| AC8. AC1 і AC2 для кожного публічного методу | покрито всі методи `CharacterService`, `RaceService`, `CharacterClassService`, `CharacterSecurity` |

### Доказ для AC4

Логіку навмисно зламано (у `CharacterService.create` закоментовано `character.setOwnerId(ownerId)`), після чого тест
`create_validRequest_savesCharacterWithOwnerRaceAndClass` впав. Після повернення рядка тести знову зелені. Скриншоти:
три знімки (зелений, червоний, знову зелений) у папці `docs/lab2/`.

## Покриття

JaCoCo налаштовано в `pom.xml`:

- звіт: `target/site/jacoco/index.html`;
- перевірка в `verify`: покриття рядків не нижче 60%, інакше збірка падає;
- із вимірювання виключено згенерований код MapStruct (`*MapperImpl`) і клас `DndApplication`;
- файл `lombok.config` додає анотацію `@Generated` до згенерованого Lombok-коду, щоб JaCoCo його не враховував.

## Як перевірити

```
./mvnw verify
```

Очікується `BUILD SUCCESS` і повідомлення `All coverage checks have been met`.
