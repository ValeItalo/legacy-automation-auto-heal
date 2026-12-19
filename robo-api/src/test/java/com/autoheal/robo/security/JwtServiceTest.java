package com.autoheal.robo.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "super-secure-test-secret-key-with-more-than-256-bits-for-hmac-sha256",
            3600000L
    );

    @Test
    void shouldGenerateAndValidateJwtToken() {
        String token = jwtService.generateToken("admin");

        assertThat(token).isNotBlank();
        assertThat(jwtService.isValid(token)).isTrue();
        assertThat(jwtService.extractUsername(token)).isEqualTo("admin");
    }

    @Test
    void shouldRejectInvalidToken() {
        assertThat(jwtService.isValid("invalid.jwt.token")).isFalse();
        assertThat(jwtService.isValid(null)).isFalse();
        assertThat(jwtService.isValid("")).isFalse();
    }
}
