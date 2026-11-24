package com.yourteam.dnd.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @Around-аспект: вирішує, чи викликати proceed(). Ліміт рахується окремо для кожної пари
 * "користувач + метод" за ковзним вікном. Order(10): аспект зовнішній відносно транзакції та перевірки прав.
 */
@Aspect
@Component
@Order(10)
public class RateLimitAspect {

    private final Clock clock;
    private final Map<String, Deque<Long>> callsByKey = new ConcurrentHashMap<>();

    public RateLimitAspect(Clock clock) {
        this.clock = clock;
    }

    @Around("@annotation(rateLimited)")
    public Object limit(ProceedingJoinPoint joinPoint, RateLimited rateLimited) throws Throwable {
        String key = CurrentPrincipal.name() + "|" + joinPoint.getSignature().toShortString();
        long now = clock.millis();
        long windowStart = now - rateLimited.perSeconds() * 1000L;

        Deque<Long> window = callsByKey.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst() <= windowStart) {
                window.pollFirst();
            }
            if (window.size() >= rateLimited.maxCalls()) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Перевищено ліміт: не більше " + rateLimited.maxCalls()
                                + " викликів за " + rateLimited.perSeconds() + " с");
            }
            window.addLast(now);
        }
        return joinPoint.proceed();
    }
}
