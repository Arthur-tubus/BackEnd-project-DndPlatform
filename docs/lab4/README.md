# Лабораторна №4: AOP

**Тема:** наскрізна функціональність у вигляді пари «власна анотація + аспект», навмисна демонстрація проблеми
самовиклику (self-invocation).

## Що зроблено

| Анотація | Наскрізна задача | Advice | Де застосована |
|---|---|---|---|
| `@RateLimited` | обмежує кількість викликів користувача за ковзне вікно; при перевищенні метод не виконується, клієнт отримує `429` | `@Around` | `CharacterService.create` (10 викликів за 60 с) |
| `@RetryOnFailure` | повторює виклик при тимчасових помилках БД | `@Around` | `CharacterService.update` (3 спроби) |
| `@Audited` | журнал аудиту: хто, яку дію й з яким результатом | `@AfterReturning` + `@AfterThrowing` | `create`, `update`, `delete` у `CharacterService` |

Усі анотації мають `@Retention(RUNTIME)` і `@Target(METHOD)`, а pointcut кожного аспекту використовує `@annotation(...)`.

- `RateLimitAspect`: ковзне вікно на пару «користувач + метод», годинник винесено в бін `Clock`, щоб тестувати без реального часу.
- `RetryAspect`: повторює лише винятки зі списку `retryOn` (за замовчуванням `TransientDataAccessException`), решту кидає одразу.
- `AuditAspect`: пише в окремий логер `AUDIT` через `AuditTrail` (`action`, `outcome`, `user`, `method`, `detail`), результат
  методу не змінює й виняток не ковтає.
- Порядок аспектів (`@Order` 10, 20, 30) робить їх зовнішніми відносно транзакції: кожна спроба повтору виконується в новій
  транзакції, а аудит записується після її завершення.
- Проксі вмикає `AopConfig` (`@EnableAspectJAutoProxy(proxyTargetClass = true)`); залежність `aspectjweaver` у `pom.xml`.

## Self-invocation (навмисна демонстрація)

`AopWiringTest` на справжньому Spring AOP показує, що той самий анотований метод викликається двома способами:

- **через проксі** (з іншого біна або з тесту): advice спрацьовує, є запис аудиту;
- **через `this.method()`** усередині того самого класу: advice не спрацьовує, і жодної помилки при цьому немає.

Для `@RateLimited` самовиклик обходить ліміт: п'ять викликів через `this` проходять поспіль, хоча дозволено один. Це навмисна
ілюстрація обмеження проксі-based AOP, а не помилка. Способи виправлення: винести метод в інший бін, ін'єктувати проксі
самого себе, `AopContext.currentProxy()` або AspectJ-плетіння (weaving).

## Відповідність сценаріям

| Сценарій | Де перевіряється |
|---|---|
| Анотація + `@annotation`, advice спрацьовує при зовнішньому виклику | `AopWiringTest` |
| Видимий ефект advice (запис аудиту, `429`, повторний виклик) | `AopWiringTest`, `RateLimitAspectTest`, `RetryAspectTest`, `AuditAspectTest` |
| Самовиклик не активує аспект | `AopWiringTest`: `selfInvocation_...`, `sameMethod_calledTwoWays_...`, `rateLimit_selfInvocationBypassesTheLimitSilently` |
| Unit-тест advice з моком `ProceedingJoinPoint`, без Spring-контексту | `RateLimitAspectTest`, `RetryAspectTest`: перевіряється, чи і скільки разів викликається `proceed()`; для `@Audited` мок `JoinPoint`, бо `ProceedingJoinPoint` існує лише в `@Around` |

## Як перевірити

```
./mvnw verify
```

Вручну на запущеному застосунку (токен `user1`, створення персонажа 12 разів поспіль): спроби 1-10 повертають `201`,
11 і 12 повертають `429`. У консолі з'являються рядки `AUDIT ... action=CHARACTER_CREATE outcome=SUCCESS`.
