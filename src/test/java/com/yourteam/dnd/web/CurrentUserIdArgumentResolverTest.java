package com.yourteam.dnd.web;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class CurrentUserIdArgumentResolverTest {

    private final CurrentUserIdArgumentResolver resolver = new CurrentUserIdArgumentResolver();

    @SuppressWarnings("unused")
    static class Fixtures {
        void annotatedString(@CurrentUserId String userId) {
        }

        void annotatedNumber(@CurrentUserId Long userId) {
        }

        void plainString(String userId) {
        }
    }

    // ---------- AC6: supportsParameter ----------

    @Test
    void supportsParameter_annotatedStringParameter_returnsTrue() throws Exception {
        // Arrange
        MethodParameter parameter = parameterOf("annotatedString", String.class);

        // Act
        boolean supported = resolver.supportsParameter(parameter);

        // Assert
        assertThat(supported).isTrue();
    }

    @Test
    void supportsParameter_parameterWithoutAnnotation_returnsFalse() throws Exception {
        // Arrange
        MethodParameter parameter = parameterOf("plainString", String.class);

        // Act
        boolean supported = resolver.supportsParameter(parameter);

        // Assert
        assertThat(supported).isFalse();
    }

    @Test
    void supportsParameter_annotatedParameterOfWrongType_returnsFalse() throws Exception {
        // Arrange
        MethodParameter parameter = parameterOf("annotatedNumber", Long.class);

        // Act
        boolean supported = resolver.supportsParameter(parameter);

        // Assert
        assertThat(supported).isFalse();
    }

    // ---------- AC7: resolveArgument ----------

    @Test
    void resolveArgument_authenticatedRequest_returnsPrincipalNameAsString() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setUserPrincipal(() -> "user-1");
        MethodParameter parameter = parameterOf("annotatedString", String.class);

        // Act
        Object resolved = resolver.resolveArgument(parameter, null, new ServletWebRequest(request), null);

        // Assert
        assertThat(resolved).isInstanceOf(String.class).isEqualTo("user-1");
    }

    @Test
    void resolveArgument_requestWithoutPrincipal_throwsUnauthorized() throws Exception {
        // Arrange
        MethodParameter parameter = parameterOf("annotatedString", String.class);
        ServletWebRequest anonymous = new ServletWebRequest(new MockHttpServletRequest());

        // Act
        Throwable thrown = catchThrowable(() -> resolver.resolveArgument(parameter, null, anonymous, null));

        // Assert
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) thrown).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private static MethodParameter parameterOf(String methodName, Class<?> type) throws NoSuchMethodException {
        Method method = Fixtures.class.getDeclaredMethod(methodName, type);
        return new MethodParameter(method, 0);
    }
}
