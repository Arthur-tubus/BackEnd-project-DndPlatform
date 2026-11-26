package com.yourteam.dnd.async;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/** Помилки методів @Async void нікому не повертаються, тому їх обов'язково фіксуємо в логах. */
@Component
public class LoggingAsyncExceptionHandler implements AsyncUncaughtExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(LoggingAsyncExceptionHandler.class);

    @Override
    public void handleUncaughtException(Throwable ex, Method method, Object... params) {
        log.error("Необроблена помилка в асинхронному методі {}.{}: {}",
                method.getDeclaringClass().getSimpleName(), method.getName(), ex.toString(), ex);
    }
}
