package com.elfilo.barberia.reserva;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonFormat;

/** Cómo se devuelve una reserva al frontend. */
public record ReservaDto(
        UUID id,
        String servicioId,
        String servicioNombre,
        int precio,
        String barberoId,
        String barberoNombre,
        LocalDate fecha,
        @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
        @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
        String nombreCliente,
        String telefono,
        EstadoReserva estado) {

    static ReservaDto de(Reserva r) {
        return new ReservaDto(r.getId(), r.getServicio().getId(), r.getServicio().getNombre(),
                r.getServicio().getPrecio(), r.getBarbero().getId(), r.getBarbero().getNombre(),
                r.getInicio().toLocalDate(), r.getInicio().toLocalTime(), r.getFin().toLocalTime(),
                r.getNombreCliente(), r.getTelefono(), r.getEstado());
    }
}
