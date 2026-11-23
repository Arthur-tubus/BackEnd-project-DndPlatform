package com.yourteam.dnd.character.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Правило балансу характеристик: сила, спритність, витривалість та інтелект
 * не можуть бути нижчими за 30% від найбільшої з шести характеристик персонажа.
 * Мудрість і харизма цим правилом не перевіряються.
 * Анотація стоїть на класі DTO, бо правило порівнює кілька полів між собою.
 */
@Documented
@Constraint(validatedBy = StatBalanceValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidStatBalance {

    String message() default "Основні характеристики не можуть бути нижчими за 30% від найбільшої";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
