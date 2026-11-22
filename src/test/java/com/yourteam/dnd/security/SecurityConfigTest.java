package com.yourteam.dnd.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Перевіряємо лише мапінг ролей Keycloak. Spring-контекст не потрібен. */
class SecurityConfigTest {

    private static final Instant ISSUED_AT = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant EXPIRES_AT = Instant.parse("2026-01-01T01:00:00Z");

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void jwtConverter_tokenWithRealmRoles_mapsRolesWithRolePrefix() {
        // Arrange
        JwtAuthenticationConverter converter = config.jwtAuthenticationConverter();
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("user-1")
                .claim("realm_access", Map.of("roles", List.of("USER", "ADMIN")))
                .build();

        // Act
        Collection<GrantedAuthority> authorities = converter.convert(jwt).getAuthorities();

        // Assert
        assertThat(authorities).extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_USER", "ROLE_ADMIN");
    }

    @Test
    void jwtConverter_tokenWithoutRealmAccess_hasNoRoleAuthorities() {
        // Arrange
        JwtAuthenticationConverter converter = config.jwtAuthenticationConverter();
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("user-1")
                .claim("scope", "openid")
                .build();

        // Act
        Collection<GrantedAuthority> authorities = converter.convert(jwt).getAuthorities();

        // Assert
        assertThat(authorities).extracting(GrantedAuthority::getAuthority)
                .noneMatch(authority -> authority.startsWith("ROLE_"));
    }

    @Test
    void userAuthoritiesMapper_oidcAuthorityWithRealmRoles_addsRoleAuthoritiesAndKeepsOriginal() {
        // Arrange
        GrantedAuthoritiesMapper mapper = config.userAuthoritiesMapper();
        OidcIdToken idToken = new OidcIdToken("token", ISSUED_AT, EXPIRES_AT,
                Map.of("sub", "user-1", "realm_access", Map.of("roles", List.of("ADMIN"))));
        OidcUserAuthority oidcAuthority = new OidcUserAuthority(idToken);

        // Act
        List<GrantedAuthority> result = new ArrayList<>(mapper.mapAuthorities(List.of(oidcAuthority)));

        // Assert
        assertThat(result).contains(oidcAuthority);
        assertThat(result).extracting(GrantedAuthority::getAuthority).contains("ROLE_ADMIN");
    }

    @Test
    void userAuthoritiesMapper_nonOidcAuthority_leavesAuthoritiesUnchanged() {
        // Arrange
        GrantedAuthoritiesMapper mapper = config.userAuthoritiesMapper();
        SimpleGrantedAuthority scope = new SimpleGrantedAuthority("SCOPE_profile");

        // Act
        List<GrantedAuthority> result = new ArrayList<>(mapper.mapAuthorities(List.of(scope)));

        // Assert
        assertThat(result).containsExactly(scope);
    }
}
