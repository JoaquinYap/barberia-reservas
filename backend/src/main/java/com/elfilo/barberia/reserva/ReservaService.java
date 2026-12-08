package com.elfilo.barberia.reserva;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.elfilo.barberia.catalogo.Barbero;
import com.elfilo.barberia.disponibilidad.CalculadoraDisponibilidad;
import com.elfilo.barberia.disponibilidad.DisponibilidadService;
import com.elfilo.barberia.disponibilidad.DisponibilidadService.Agenda;
import com.elfilo.barberia.disponibilidad.HorarioDisponible;
import com.elfilo.barberia.error.ApiException;

@Service
public class ReservaService {

    private static final String HORARIO_OCUPADO = "Ese horario se acaba de ocupar. Elegí otro, por favor.";

    private final ReservaRepository reservas;
    private final DisponibilidadService disponibilidad;
    private final Clock clock;

    public ReservaService(ReservaRepository reservas, DisponibilidadService disponibilidad, Clock clock) {
        this.reservas = reservas;
        this.disponibilidad = disponibilidad;
        this.clock = clock;
    }

    /**
     * Crea una reserva. Primero revisa la disponibilidad (para dar un mensaje
     * claro), pero la garantía final la da la base de datos: si dos personas
     * reservan el mismo turno al mismo tiempo, la restricción
     * {@code reserva_sin_superposicion} rechaza la segunda.
     */
    @Transactional
    public ReservaDto crear(NuevaReservaRequest pedido) {
        LocalDateTime inicio = pedido.fecha().atTime(pedido.hora());
        if (!inicio.isAfter(LocalDateTime.now(clock))) {
            throw ApiException.reglaDeNegocio("Ese horario ya pasó.");
        }

        Agenda agenda = disponibilidad.agendaDelDia(pedido.fecha(), pedido.servicioId(), pedido.barberoId());
        if (agenda.cerrado()) {
            throw ApiException.reglaDeNegocio("La barbería está cerrada ese día.");
        }

        HorarioDisponible horario = agenda.horarios().stream()
                .filter(h -> h.hora().equals(pedido.hora()))
                .findFirst()
                .orElseThrow(() -> ApiException.reglaDeNegocio(
                        "Ese horario no está dentro de la atención para este servicio."));
        if (!horario.disponible()) {
            throw ApiException.conflicto(HORARIO_OCUPADO);
        }

        String barberoId = pedido.barberoId() != null
                ? pedido.barberoId()
                : CalculadoraDisponibilidad.elegirBarbero(horario.barberosLibres(), agenda.ocupados()).orElseThrow();
        Barbero barbero = agenda.equipo().stream()
                .filter(b -> b.getId().equals(barberoId))
                .findFirst()
                .orElseThrow();

        Reserva reserva = new Reserva(agenda.servicio(), barbero, inicio, pedido.nombreCliente().strip(),
                limpiarTelefono(pedido.telefono()));
        try {
            reservas.saveAndFlush(reserva);
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflicto(HORARIO_OCUPADO);
        }
        return ReservaDto.de(reserva);
    }

    @Transactional(readOnly = true)
    public ReservaDto buscar(UUID id) {
        return reservas.findById(id)
                .map(ReservaDto::de)
                .orElseThrow(() -> ApiException.noEncontrado("No existe esa reserva."));
    }

    private static String limpiarTelefono(String telefono) {
        return telefono == null || telefono.isBlank() ? null : telefono.strip();
    }
}
