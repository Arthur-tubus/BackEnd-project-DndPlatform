package com.yourteam.dnd.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Параметр контролера (тип String), у який підставляється ідентифікатор поточного
 * автентифікованого користувача (sub із токена). Значення знаходить {@link CurrentUserIdArgumentResolver}.
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUserId {
}
