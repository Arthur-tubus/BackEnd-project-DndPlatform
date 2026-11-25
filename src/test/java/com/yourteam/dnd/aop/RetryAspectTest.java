package com.yourteam.dnd.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Чистий unit-тест advice: ProceedingJoinPoint замоканий, Spring-контексту немає. */
@ExtendWith(MockitoExtension.class)
class RetryAspectTest {

    @Mock private ProceedingJoinPoint joinPoint;
    @Mock private Signature signature;

    private final RetryAspect aspect = new RetryAspect();
    private RetryOnFailure threeAttempts;
    private RetryOnFailure zeroAttempts;

    static class Fixtures {
        @RetryOnFailure(maxAttempts = 3)
        void threeAttempts() {
        }

        @RetryOnFailure(maxAttempts = 0)
        void zeroAttempts() {
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        threeAttempts = Fixtures.class.getDeclaredMethod("threeAttempts").getAnnotation(RetryOnFailure.class);
        zeroAttempts = Fixtures.class.getDeclaredMethod("zeroAttempts").getAnnotation(RetryOnFailure.class);
        lenient().when(joinPoint.getSignature()).thenReturn(signature);
        lenient().when(signature.toShortString()).thenReturn("CharacterService.update(..)");
    }

    @Test
    void retry_firstAttemptSucceeds_proceedsOnceAndReturnsResult() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenReturn("saved");

        // Act
        Object result = aspect.retry(joinPoint, threeAttempts);

        // Assert
        assertThat(result).isEqualTo("saved");
        verify(joinPoint, times(1)).proceed();
    }

    @Test
    void retry_transientFailureThenSuccess_retriesAndReturnsResult() throws Throwable {
        // Arrange
        when(joinPoint.proceed())
                .thenThrow(new CannotAcquireLockException("lock"))
                .thenReturn("saved");

        // Act
        Object result = aspect.retry(joinPoint, threeAttempts);

        // Assert
        assertThat(result).isEqualTo("saved");
        verify(joinPoint, times(2)).proceed();
    }

    @Test
    void retry_allAttemptsFail_throwsLastExceptionAfterMaxAttempts() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenThrow(new CannotAcquireLockException("lock"));

        // Act
        Throwable thrown = catchThrowable(() -> aspect.retry(joinPoint, threeAttempts));

        // Assert
        assertThat(thrown).isInstanceOf(CannotAcquireLockException.class);
        verify(joinPoint, times(3)).proceed();
    }

    @Test
    void retry_nonRetryableException_isThrownImmediatelyWithoutRetry() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenThrow(new IllegalArgumentException("bad input"));

        // Act
        Throwable thrown = catchThrowable(() -> aspect.retry(joinPoint, threeAttempts));

        // Assert
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);
        verify(joinPoint, times(1)).proceed();
    }

    @Test
    void retry_maxAttemptsBelowOne_stillTriesExactlyOnce() throws Throwable {
        // Arrange
        when(joinPoint.proceed()).thenThrow(new CannotAcquireLockException("lock"));

        // Act
        Throwable thrown = catchThrowable(() -> aspect.retry(joinPoint, zeroAttempts));

        // Assert
        assertThat(thrown).isInstanceOf(CannotAcquireLockException.class);
        verify(joinPoint, times(1)).proceed();
    }
}
