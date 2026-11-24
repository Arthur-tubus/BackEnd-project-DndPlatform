package com.yourteam.dnd.aop;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Обмежує кількість викликів методу одним користувачем за ковзне вікно часу.
 * Обробляється {@link RateLimitAspect}: при перевищенні ліміту метод не виконується,
 * а клієнт отримує 429 Too Many Requests.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimited {

    /** Максимум викликів у вікні. */
    int maxCalls() default 10;

    /** Довжина вікна в секундах. */
    int perSeconds() default 60;
}
