package com.yourteam.dnd.aop;

import org.springframework.dao.TransientDataAccessException;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Повторює виклик методу, якщо він упав із тимчасовою помилкою (за замовчуванням помилки доступу до БД,
 * як-от взаємне блокування). Обробляється {@link RetryAspect}.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RetryOnFailure {

    /** Загальна кількість спроб, включно з першою. */
    int maxAttempts() default 3;

    /** Типи винятків, після яких має сенс повторити виклик. */
    Class<? extends Throwable>[] retryOn() default {TransientDataAccessException.class};
}
