package com.yourteam.dnd.aop;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Аспект має after-advice, тому тут мок JoinPoint (ProceedingJoinPoint існує лише для @Around). */
@ExtendWith(MockitoExtension.class)
class AuditAspectTest {

    @Mock private AuditTrail auditTrail;
    @Mock private JoinPoint joinPoint;
    @Mock private Signature signature;

    private AuditAspect aspect;
    private Audited audited;

    static class Fixtures {
        @Audited(action = "CHARACTER_CREATE")
        void create() {
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        aspect = new AuditAspect(auditTrail);
        audited = Fixtures.class.getDeclaredMethod("create").getAnnotation(Audited.class);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user-1", "pw"));
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("CharacterService.create(..)");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void auditSuccess_methodReturned_recordsSuccessEventWithActionUserAndMethod() {
        // Arrange (контекст налаштовано в setUp)

        // Act
        aspect.auditSuccess(joinPoint, audited);

        // Assert
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditTrail).record(captor.capture());
        AuditEvent event = captor.getValue();
        assertThat(event.action()).isEqualTo("CHARACTER_CREATE");
        assertThat(event.outcome()).isEqualTo("SUCCESS");
        assertThat(event.user()).isEqualTo("user-1");
        assertThat(event.method()).isEqualTo("CharacterService.create(..)");
    }

    @Test
    void auditFailure_methodThrew_recordsFailureEventWithExceptionDetail() {
        // Arrange
        IllegalStateException failure = new IllegalStateException("boom");

        // Act
        aspect.auditFailure(joinPoint, audited, failure);

        // Assert
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditTrail).record(captor.capture());
        AuditEvent event = captor.getValue();
        assertThat(event.outcome()).isEqualTo("FAILURE");
        assertThat(event.detail()).contains("IllegalStateException").contains("boom");
    }

    @Test
    void auditSuccess_noAuthentication_recordsAnonymousUser() {
        // Arrange
        SecurityContextHolder.clearContext();

        // Act
        aspect.auditSuccess(joinPoint, audited);

        // Assert
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditTrail).record(captor.capture());
        assertThat(captor.getValue().user()).isEqualTo("anonymous");
    }
}
