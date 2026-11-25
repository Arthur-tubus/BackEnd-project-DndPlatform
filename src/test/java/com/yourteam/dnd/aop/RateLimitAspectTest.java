package com.yourteam.dnd.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Чистий unit-тест advice: ProceedingJoinPoint замоканий, Spring-контексту немає. */
@ExtendWith(MockitoExtension.class)
class RateLimitAspectTest {

    @Mock private ProceedingJoinPoint joinPoint;
    @Mock private Signature signature;

    private final MutableClock clock = new MutableClock();
    private RateLimitAspect aspect;
    private RateLimited twoPerMinute;

    static class Fixtures {
        @RateLimited(maxCalls = 2, perSeconds = 60)
        void twoPerMinute() {
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        aspect = new RateLimitAspect(clock);
        twoPerMinute = Fixtures.class.getDeclaredMethod("twoPerMinute").getAnnotation(RateLimited.class);
        login("user-1");
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("CharacterService.create(..)");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void limit_callsBelowLimit_proceedEveryTimeAndReturnMethodResult() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenReturn("created");

        // Act
        Object first = aspect.limit(joinPoint, twoPerMinute);
        Object second = aspect.limit(joinPoint, twoPerMinute);

        // Assert
        assertThat(first).isEqualTo("created");
        assertThat(second).isEqualTo("created");
        verify(joinPoint, times(2)).proceed();
    }

    @Test
    void limit_limitReached_throwsTooManyRequestsAndDoesNotProceed() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenReturn("created");
        aspect.limit(joinPoint, twoPerMinute);
        aspect.limit(joinPoint, twoPerMinute);

        // Act
        Throwable thrown = catchThrowable(() -> aspect.limit(joinPoint, twoPerMinute));

        // Assert
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
        ResponseStatusException exception = (ResponseStatusException) thrown;
        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(exception.getReason()).contains("2").contains("60");
        verify(joinPoint, times(2)).proceed();
    }

    @Test
    void limit_windowHasPassed_allowsCallsAgain() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenReturn("created");
        aspect.limit(joinPoint, twoPerMinute);
        aspect.limit(joinPoint, twoPerMinute);
        clock.advance(Duration.ofSeconds(61));

        // Act
        Object result = aspect.limit(joinPoint, twoPerMinute);

        // Assert
        assertThat(result).isEqualTo("created");
        verify(joinPoint, times(3)).proceed();
    }

    @Test
    void limit_callExactlyWhenOldestCallLeavesWindow_isAllowed() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenReturn("created");
        aspect.limit(joinPoint, twoPerMinute);
        aspect.limit(joinPoint, twoPerMinute);
        clock.advance(Duration.ofSeconds(60));

        // Act
        Object result = aspect.limit(joinPoint, twoPerMinute);

        // Assert
        assertThat(result).isEqualTo("created");
    }

    @Test
    void limit_differentUsers_haveSeparateCounters() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenReturn("created");
        aspect.limit(joinPoint, twoPerMinute);
        aspect.limit(joinPoint, twoPerMinute);
        login("user-2");

        // Act
        Object result = aspect.limit(joinPoint, twoPerMinute);

        // Assert
        assertThat(result).isEqualTo("created");
        verify(joinPoint, times(3)).proceed();
    }

    @Test
    void limit_methodThrows_exceptionPropagatesToCaller() throws Throwable {
        // Arrange
        IllegalStateException failure = new IllegalStateException("boom");
        when(joinPoint.proceed()).thenThrow(failure);

        // Act
        Throwable thrown = catchThrowable(() -> aspect.limit(joinPoint, twoPerMinute));

        // Assert
        assertThat(thrown).isSameAs(failure);
    }

    private static void login(String user) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(user, "pw"));
    }

    /** Годинник, яким керує тест: жодних Thread.sleep і реального часу. */
    static class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
