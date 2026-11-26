package com.yourteam.dnd.async;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CharacterNotifierTest {

    @Mock private MailGateway mailGateway;

    @InjectMocks private CharacterNotifier notifier;

    @Test
    void notifyCreated_validArguments_sendsMailToOwnerWithCharacterName() {
        // Arrange (нічого додатково)

        // Act
        notifier.notifyCreated("owner-1", "Thorin");

        // Assert
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mailGateway).send(eq("owner-1"), anyString(), body.capture());
        assertThat(body.getValue()).contains("Thorin");
    }

    @Test
    void notifyCreated_gatewayFails_exceptionIsNotSwallowedSoAsyncHandlerCanReportIt() {
        // Arrange
        doThrow(new IllegalStateException("smtp down")).when(mailGateway).send(any(), any(), any());

        // Act
        Throwable thrown = catchThrowable(() -> notifier.notifyCreated("owner-1", "Thorin"));

        // Assert
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessage("smtp down");
    }
}
