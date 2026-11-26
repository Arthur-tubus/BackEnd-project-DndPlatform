# Лабораторна №3: Анотації

**Тема:** три власні анотації трьох різних типів: Bean Validation constraint, композитна анотація, анотація-резолвер
аргументів MVC.

## Що зроблено

| Тип | Анотація | Що робить |
|---|---|---|
| 1. Bean Validation | `@ValidStatBalance` на `CharacterRequest` | сила, спритність, витривалість та інтелект не можуть бути нижчими за 30% від найбільшої з шести характеристик |
| 2. Композитна | `@PostCreated` | замінює пару `@PostMapping` + `@ResponseStatus(CREATED)`, шлях задається через `@AliasFor` |
| 3. Резолвер аргументів | `@CurrentUserId` + `CurrentUserIdArgumentResolver` | підставляє в параметр контролера id поточного користувача |

### `@ValidStatBalance`

- Анотація на рівні класу (`@Constraint(validatedBy = StatBalanceValidator.class)`), валідатор знаходить Bean Validation
  сам, вручну його ніде не створюємо.
- Правило: мінімум = 30% від найбільшої з шести характеристик, округлення вгору (при найбільшій 16 мінімум 5, при 30 мінімум 9).
  Мудрість і харизма не перевіряються, але враховуються при пошуку найбільшої.
- Для кожного занадто низького стату формується окреме порушення з назвою поля та зрозумілим повідомленням, наприклад
  «Витривалість (8) нижча за 30% від найбільшої характеристики (30): мінімум 9».
- `ApiExceptionHandler` повертає клієнту перелік порушень у відповіді `400`.

### `@PostCreated`

Побудована так само, як Spring будує `@PostMapping`: `@RequestMapping(method = POST)` + `@ResponseStatus(CREATED)`, атрибут
`value` прокинуто через `@AliasFor`. Застосована до методів `create` у контролерах персонажів, рас і класів.

### `@CurrentUserId`

`CurrentUserIdArgumentResolver` реалізує `HandlerMethodArgumentResolver`: підтримує параметри типу `String` із цією
анотацією й повертає ім'я автентифікованого користувача (`sub` із токена). Без користувача кидає `401`. Резолвер
реєструє `WebConfig`. Використано в `CharacterController` (`getMine`, `create`).

## Відповідність критеріям

| Критерій | Де перевіряється |
|---|---|
| AC1. `@Constraint(validatedBy)` на класі, без ручного створення валідатора | `StatBalanceValidatorTest`: метадані анотації, пошук валідатора через `Validation.buildDefaultValidatorFactory()` |
| AC2. Коректні дані без порушень | `StatBalanceValidatorTest`: збалансований набір, рівно 30%, мудрість і харизма нижче порога |
| AC3. Порушення з чітким повідомленням | `StatBalanceValidatorTest`: ім'я поля, значення, найбільша характеристика, мінімум; `CharacterControllerWebTest`: запит повертає `400` |
| AC4. Композитна анотація дає ті самі мета-анотації | `PostCreatedTest`: у методу є `@RequestMapping(POST)` і `@ResponseStatus(CREATED)` |
| AC5. Та сама поведінка в запиті | `PostCreatedTest`: `POST` повертає `201`, `PUT` на той самий шлях `405`, шлях через `@AliasFor` працює |
| AC6. `supportsParameter` true і false | `CurrentUserIdArgumentResolverTest`: з анотацією `String` true; без анотації і з анотацією на `Long` false |
| AC7. `resolveArgument` повертає значення правильного типу | `CurrentUserIdArgumentResolverTest`: повертає `String` з іменем; без користувача `401` |
| AC8. Значення реально використовується в методі | `CharacterControllerWebTest`: сервіс отримує id, який видобув резолвер |

Тести працюють без Spring-контексту: `Validator` напряму та standalone MockMvc.

## Як перевірити

```
./mvnw verify
```

У UI: створити персонажа із силою 30 і витривалістю 8, має бути відмова з повідомленням про мінімум 9.
