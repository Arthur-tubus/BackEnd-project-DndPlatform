package com.yourteam.dnd.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class CurrentUserTest {

    private final CurrentUser currentUser = new CurrentUser();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void id_authenticatedUser_returnsAuthenticationName() {
        // Arrange
        SecurityContextHolder.getContext()
                .setAuthentication(new TestingAuthenticationToken("user-1", "pw", "ROLE_USER"));

        // Act
        String id = currentUser.id();

        // Assert
        assertThat(id).isEqualTo("user-1");
    }

    @Test
    void id_noAuthentication_returnsDevUser() {
        // Arrange
        SecurityContextHolder.clearContext();

        // Act
        String id = currentUser.id();

        // Assert
        assertThat(id).isEqualTo("dev-user");
    }

    @Test
    void id_anonymousAuthentication_returnsDevUser() {
        // Arrange
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymous", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        // Act
        String id = currentUser.id();

        // Assert
        assertThat(id).isEqualTo("dev-user");
    }
}
