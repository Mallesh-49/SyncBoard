package com.collabspace.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtTokenProviderTest {

    private static final String SECRET = "test-secret-key-for-unit-and-integration-tests-32-chars";

    @Test
    void generatesAndValidatesToken() {
        JwtTokenProvider provider = new JwtTokenProvider(new JwtProperties(SECRET, 60_000L));
        UUID userId = UUID.randomUUID();

        String token = provider.generateToken(userId, "dev@collabspace.io");

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.extractUserId(token)).isEqualTo(userId);
    }

    @Test
    void rejectsTamperedOrExpiredToken() {
        JwtTokenProvider provider = new JwtTokenProvider(new JwtProperties(SECRET, 60_000L));
        String token = provider.generateToken(UUID.randomUUID(), "dev@collabspace.io");

        assertThat(provider.validateToken(token + "tampered")).isFalse();

        JwtTokenProvider expiredProvider = new JwtTokenProvider(new JwtProperties(SECRET, -1000L));
        String expiredToken = expiredProvider.generateToken(UUID.randomUUID(), "dev@collabspace.io");
        assertThat(provider.validateToken(expiredToken)).isFalse();
    }

    @Test
    void rejectsShortSecret() {
        assertThatThrownBy(() -> new JwtTokenProvider(new JwtProperties("too-short", 60_000L)))
                .isInstanceOf(IllegalStateException.class);
    }
}
