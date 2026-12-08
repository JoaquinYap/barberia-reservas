package com.elfilo.barberia;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Configuración compartida por los tests de integración:
 * <ul>
 * <li>Levanta un PostgreSQL real en Docker (Testcontainers). {@code @ServiceConnection}
 * hace que Spring se conecte solo a ese contenedor.</li>
 * <li>Fija el reloj en el miércoles 9/12/2026 a las 9:00, para que los tests no
 * dependan del día en que se corran.</li>
 * </ul>
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

    public static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    public static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 9, 0);

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16-alpine");
    }

    @Bean
    @Primary
    Clock relojFijo() {
        return Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
    }
}
