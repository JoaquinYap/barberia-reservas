package com.elfilo.barberia.reserva;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos que manda el frontend para reservar. Las anotaciones validan el
 * formato antes de llegar al servicio; si algo falla, la API responde 400
 * indicando qué campo está mal.
 *
 * @param barberoId {@code null} para "sin preferencia"
 */
public record NuevaReservaRequest(
        @NotBlank(message = "Elegí un servicio.") String servicioId,
        String barberoId,
        @NotNull(message = "Elegí un día.") LocalDate fecha,
        @NotNull(message = "Elegí un horario.") @JsonFormat(pattern = "HH:mm") LocalTime hora,
        @NotBlank(message = "Ingresá tu nombre.") @Size(max = 80, message = "El nombre es demasiado largo.") String nombreCliente,
        @Size(max = 30, message = "El teléfono es demasiado largo.")
        @Pattern(regexp = "^[0-9+()\\-\\s]*$", message = "El teléfono solo puede tener números, espacios, +, - y paréntesis.")
        String telefono) {
}
