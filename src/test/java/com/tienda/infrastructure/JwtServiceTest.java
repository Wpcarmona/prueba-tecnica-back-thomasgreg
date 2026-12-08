package com.tienda.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tienda.application.AuthenticatedUser;
import com.tienda.domain.model.Role;
import com.tienda.domain.model.User;
import com.tienda.infrastructure.security.JwtService;
import io.jsonwebtoken.JwtException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "una-clave-de-prueba-bastante-larga-para-hmac-256";
    private static final Instant NOW = Instant.parse("2026-12-08T15:00:00Z");

    private final User user = new User(7L, "Ana", "ana@test.com", "hash", Role.ADMIN, true);

    private JwtService serviceAt(Instant instant, String secret) {
        return new JwtService(secret, 8, Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("Un token generado se puede leer y trae id, nombre y rol")
    void roundTrip() {
        JwtService service = serviceAt(NOW, SECRET);

        AuthenticatedUser parsed = service.parse(service.generate(user));

        assertThat(parsed).isEqualTo(new AuthenticatedUser(7L, "Ana", Role.ADMIN));
    }

    @Test
    @DisplayName("Un token vencido se rechaza")
    void expired() {
        String token = serviceAt(NOW, SECRET).generate(user);
        JwtService later = serviceAt(NOW.plus(Duration.ofHours(9)), SECRET);

        assertThatThrownBy(() -> later.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Un token firmado con otra clave se rechaza")
    void wrongKey() {
        String token = serviceAt(NOW, "otra-clave-completamente-distinta-de-32-bytes-o-mas").generate(user);

        assertThatThrownBy(() -> serviceAt(NOW, SECRET).parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Un texto cualquiera no es un token válido")
    void garbage() {
        assertThatThrownBy(() -> serviceAt(NOW, SECRET).parse("esto-no-es-un-jwt")).isInstanceOf(JwtException.class);
    }
}
