package com.yourteam.dnd.async;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * Явно налаштований пул потоків для повільних побічних ефектів: розмір пулу, місткість черги
 * та префікс імені потоку задано тут, а не залишено значення за замовчуванням.
 * Значення можна змінити у application.yml (app.async.*), у тестах вони задаються окремо.
 */
@Configuration
public class AsyncExecutorConfig {

    public static final String DOMAIN_EXECUTOR = "domainTaskExecutor";

    @Bean(name = DOMAIN_EXECUTOR)
    public ThreadPoolTaskExecutor domainTaskExecutor(
            @Value("${app.async.core-size:4}") int coreSize,
            @Value("${app.async.max-size:8}") int maxSize,
            @Value("${app.async.queue-capacity:50}") int queueCapacity,
            @Value("${app.async.thread-prefix:dnd-async-}") String threadPrefix) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(coreSize);
        executor.setMaxPoolSize(maxSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix(threadPrefix);
        // Свідоме рішення: при переповненні кидаємо виняток (TaskRejectedException), а не виконуємо
        // завдання у потоці виклику. Його обробляє AsyncExceptionAdvice (503) або сам викликаючий код.
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        return executor;
    }
}
