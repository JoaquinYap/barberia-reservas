package com.elfilo.barberia.config;

import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración propia del negocio, leída de la sección {@code barberia:}
 * de application.yml.
 *
 * @param zonaHoraria        zona horaria del local
 * @param intervaloTurnosMin cada cuántos minutos puede empezar un turno
 * @param corsOrigenes       orígenes del frontend que pueden llamar a la API
 */
@ConfigurationProperties(prefix = "barberia")
public record BarberiaProperties(ZoneId zonaHoraria, int intervaloTurnosMin, List<String> corsOrigenes) {
}
