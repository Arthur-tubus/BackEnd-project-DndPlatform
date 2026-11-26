package com.yourteam.dnd.async;

import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.Executor;

/**
 * Вмикає @Async і робить наш пул виконавцем за замовчуванням для @Async, а також підключає
 * обробник необроблених помилок для методів @Async з типом void.
 */
@Configuration
@EnableAsync(proxyTargetClass = true)
public class AsyncConfig implements AsyncConfigurer {

    private final Executor executor;
    private final AsyncUncaughtExceptionHandler exceptionHandler;

    public AsyncConfig(@Qualifier(AsyncExecutorConfig.DOMAIN_EXECUTOR) Executor executor,
                       AsyncUncaughtExceptionHandler exceptionHandler) {
        this.executor = executor;
        this.exceptionHandler = exceptionHandler;
    }

    @Override
    public Executor getAsyncExecutor() {
        return executor;
    }

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return exceptionHandler;
    }
}
