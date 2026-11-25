package com.yourteam.dnd.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * @Around-аспект: може викликати proceed() кілька разів. Order(20) робить його зовнішнім відносно
 * транзакції (її порядок найнижчий), тож кожна спроба виконується у новій транзакції.
 */
@Aspect
@Component
@Order(20)
public class RetryAspect {

    private static final Logger log = LoggerFactory.getLogger(RetryAspect.class);

    @Around("@annotation(retryOnFailure)")
    public Object retry(ProceedingJoinPoint joinPoint, RetryOnFailure retryOnFailure) throws Throwable {
        int maxAttempts = Math.max(1, retryOnFailure.maxAttempts());

        for (int attempt = 1; ; attempt++) {
            try {
                return joinPoint.proceed();
            } catch (Throwable failure) {
                if (attempt >= maxAttempts || !isRetryable(failure, retryOnFailure)) {
                    throw failure;
                }
                log.warn("Спроба {}/{} методу {} не вдалася ({}), повторюємо",
                        attempt, maxAttempts, joinPoint.getSignature().toShortString(),
                        failure.getClass().getSimpleName());
            }
        }
    }

    private static boolean isRetryable(Throwable failure, RetryOnFailure retryOnFailure) {
        return Arrays.stream(retryOnFailure.retryOn()).anyMatch(type -> type.isInstance(failure));
    }
}
