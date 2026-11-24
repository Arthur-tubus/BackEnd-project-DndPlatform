package com.yourteam.dnd.aop;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Демонстрація проксі та проблеми самовиклику (self-invocation) на справжньому Spring AOP.
 * Це легкий контекст: без Spring Boot, бази даних і мережі.
 * Відсутність спрацювання аспекту при виклику через this це НАВМИСНИЙ приклад, а не помилка.
 */
@ExtendWith(MockitoExtension.class)
class AopWiringTest {

    @Mock private AuditTrail auditTrail;

    private AnnotationConfigApplicationContext context;
    private DemoService demo;

    /** Тестовий бін: один і той самий анотований метод можна викликати двома шляхами. */
    public static class DemoService {

        @Audited(action = "DEMO_RENAME")
        public String rename(String name) {
            return name.trim();
        }

        /** Самовиклик: this.rename(...) іде повз проксі, тому аспект не спрацьовує. */
        public String renameViaThis(String name) {
            return this.rename(name);
        }

        @RateLimited(maxCalls = 1, perSeconds = 60)
        public String ping() {
            return "pong";
        }

        public String pingViaThis() {
            return this.ping();
        }
    }

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext();
        context.register(AopConfig.class, AuditAspect.class, RateLimitAspect.class, DemoService.class);
        context.registerBean(AuditTrail.class, () -> auditTrail);
        context.refresh();
        demo = context.getBean(DemoService.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
        SecurityContextHolder.clearContext();
    }

    @Test
    void externalCall_viaSpringProxy_triggersAuditAdvice() {
        // Arrange (бін отримано з контексту, тобто це проксі)
        assertThat(AopUtils.isAopProxy(demo)).isTrue();

        // Act
        String result = demo.rename("  Thorin ");

        // Assert
        assertThat(result).isEqualTo("Thorin");
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditTrail).record(captor.capture());
        assertThat(captor.getValue().action()).isEqualTo("DEMO_RENAME");
        assertThat(captor.getValue().outcome()).isEqualTo("SUCCESS");
    }

    @Test
    void selfInvocation_viaThis_doesNotTriggerAuditAdviceAndFailsSilently() {
        // Arrange (нічого додатково)

        // Act
        String result = demo.renameViaThis("  Thorin ");

        // Assert: метод відпрацював, помилки немає, але аудиту теж немає
        assertThat(result).isEqualTo("Thorin");
        verifyNoInteractions(auditTrail);
    }

    @Test
    void sameMethod_calledTwoWays_isAuditedOnlyWhenCalledThroughProxy() {
        // Arrange (нічого додатково)

        // Act
        demo.rename("  Thorin ");
        demo.renameViaThis("  Thorin ");

        // Assert: два виклики того самого методу, але запис аудиту лише один
        verify(auditTrail, times(1)).record(any(AuditEvent.class));
    }

    @Test
    void rateLimit_externalCallsAboveLimit_areRejectedWithTooManyRequests() {
        // Arrange
        demo.ping();

        // Act
        Throwable thrown = catchThrowable(() -> demo.ping());

        // Assert
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) thrown).getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void rateLimit_selfInvocationBypassesTheLimitSilently() {
        // Arrange (ліміт: один виклик за хвилину)

        // Act
        String last = null;
        for (int i = 0; i < 5; i++) {
            last = demo.pingViaThis();
        }

        // Assert: п'ять викликів поспіль без жодного винятку
        assertThat(last).isEqualTo("pong");
    }
}
