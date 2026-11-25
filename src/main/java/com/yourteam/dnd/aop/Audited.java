package com.yourteam.dnd.aop;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає дію, яку треба записати в журнал аудиту: хто, що й з яким результатом (успіх або помилка).
 * Обробляється {@link AuditAspect}.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {

    /** Назва дії в журналі, наприклад CHARACTER_CREATE. */
    String action();
}
