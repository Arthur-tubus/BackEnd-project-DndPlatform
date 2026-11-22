package com.yourteam.dnd.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MeControllerTest {

    private final MeController controller = new MeController();

    @Test
    void me_authenticatedUser_returnsIdTypeAndSortedAuthorities() {
        // Arrange
        TestingAuthenticationToken authentication =
                new TestingAuthenticationToken("user-1", "pw", "ROLE_USER", "ROLE_ADMIN");

        // Act
        Map<String, Object> result = controller.me(authentication);

        // Assert
        assertThat(result.get("id")).isEqualTo("user-1");
        assertThat(result.get("type")).isEqualTo("TestingAuthenticationToken");
        assertThat(result.get("authorities")).isEqualTo(List.of("ROLE_ADMIN", "ROLE_USER"));
    }

    @Test
    void me_userWithoutAuthorities_returnsEmptyAuthoritiesList() {
        // Arrange
        TestingAuthenticationToken authentication = new TestingAuthenticationToken("user-2", "pw");

        // Act
        Map<String, Object> result = controller.me(authentication);

        // Assert
        assertThat(result.get("authorities")).isEqualTo(List.of());
    }

    @Test
    void csrf_validToken_returnsHeaderNameAndTokenValue() {
        // Arrange
        CsrfToken token = new DefaultCsrfToken("X-XSRF-TOKEN", "_csrf", "abc123");

        // Act
        Map<String, String> result = controller.csrf(token);

        // Assert
        assertThat(result).containsEntry("headerName", "X-XSRF-TOKEN").containsEntry("token", "abc123");
    }
}
