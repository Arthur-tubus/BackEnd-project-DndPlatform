package com.yourteam.dnd.web;

import org.springframework.core.annotation.AliasFor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Композитна анотація: POST-ендпоінт, який відповідає статусом 201 Created.
 * Замінює пару {@code @PostMapping} + {@code @ResponseStatus(HttpStatus.CREATED)}.
 * Побудована так само, як сам Spring будує @PostMapping: на основі @RequestMapping.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@RequestMapping(method = RequestMethod.POST)
@ResponseStatus(HttpStatus.CREATED)
public @interface PostCreated {

    /** Шлях ендпоінта, прокидається в {@code @RequestMapping}. */
    @AliasFor(annotation = RequestMapping.class, attribute = "value")
    String[] value() default {};
}