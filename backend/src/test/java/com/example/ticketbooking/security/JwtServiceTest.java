package com.example.ticketbooking.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ticketbooking.user.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";
    private static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");

    private JwtService serviceAt(Instant time, String secret, long expirationMinutes) {
        return new JwtService(new JwtProperties(secret, expirationMinutes), Clock.fixed(time, ZoneOffset.UTC));
    }

    @Test
    void tokenCanBeParsedBackIntoTheSameUser() {
        JwtService service = serviceAt(NOW, SECRET, 60);
        AuthUser user = new AuthUser(5L, "alice@example.com", Role.ADMIN);

        String token = service.generateToken(user);

        assertThat(service.parse(token)).contains(user);
    }

    @Test
    void expiredTokenIsRejected() {
        String token = serviceAt(NOW, SECRET, 1).generateToken(new AuthUser(1L, "a@b.com", Role.USER));

        JwtService twoMinutesLater = serviceAt(NOW.plusSeconds(120), SECRET, 1);

        assertThat(twoMinutesLater.parse(token)).isEmpty();
    }

    @Test
    void tokenIsStillValidBeforeItExpires() {
        String token = serviceAt(NOW, SECRET, 10).generateToken(new AuthUser(1L, "a@b.com", Role.USER));

        JwtService fiveMinutesLater = serviceAt(NOW.plusSeconds(300), SECRET, 10);

        assertThat(fiveMinutesLater.parse(token)).isPresent();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String forged = serviceAt(NOW, "another-secret-another-secret-another-12", 60)
                .generateToken(new AuthUser(1L, "a@b.com", Role.ADMIN));

        assertThat(serviceAt(NOW, SECRET, 60).parse(forged)).isEqualTo(Optional.empty());
    }

    @Test
    void garbageTokenIsRejected() {
        assertThat(serviceAt(NOW, SECRET, 60).parse("not-a-jwt")).isEmpty();
    }

    @Test
    void secretShorterThan32BytesIsRejected() {
        assertThatThrownBy(() -> serviceAt(NOW, "too-short", 60))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
