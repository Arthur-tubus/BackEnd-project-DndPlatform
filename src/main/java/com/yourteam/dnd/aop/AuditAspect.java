package com.yourteam.dnd.aop;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Аспект з двома after-advice: @AfterReturning записує успіх, @AfterThrowing записує помилку.
 * Жоден із них не змінює результат і не ковтає виняток: аудит лише спостерігає.
 */
@Aspect
@Component
@Order(30)
public class AuditAspect {

    private final AuditTrail auditTrail;

    public AuditAspect(AuditTrail auditTrail) {
        this.auditTrail = auditTrail;
    }

    @AfterReturning("@annotation(audited)")
    public void auditSuccess(JoinPoint joinPoint, Audited audited) {
        auditTrail.record(new AuditEvent(audited.action(), "SUCCESS", CurrentPrincipal.name(),
                joinPoint.getSignature().toShortString(), "-"));
    }

    @AfterThrowing(pointcut = "@annotation(audited)", throwing = "failure")
    public void auditFailure(JoinPoint joinPoint, Audited audited, Throwable failure) {
        auditTrail.record(new AuditEvent(audited.action(), "FAILURE", CurrentPrincipal.name(),
                joinPoint.getSignature().toShortString(),
                failure.getClass().getSimpleName() + ": " + failure.getMessage()));
    }
}
