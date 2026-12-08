package com.elfilo.barberia.disponibilidad;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.elfilo.barberia.catalogo.Barbero;
import com.elfilo.barberia.catalogo.BarberoRepository;
import com.elfilo.barberia.catalogo.HorarioAtencion;
import com.elfilo.barberia.catalogo.HorarioAtencionRepository;
import com.elfilo.barberia.catalogo.Servicio;
import com.elfilo.barberia.catalogo.ServicioRepository;
import com.elfilo.barberia.config.BarberiaProperties;
import com.elfilo.barberia.error.ApiException;
import com.elfilo.barberia.reserva.Reserva;
import com.elfilo.barberia.reserva.ReservaRepository;

/**
 * Arma la agenda de un día: busca en la base el servicio, los barberos, el
 * horario de atención y los turnos ya tomados, y le pasa todo a
 * {@link CalculadoraDisponibilidad}.
 */
@Service
public class DisponibilidadService {

    private final ServicioRepository servicios;
    private final BarberoRepository barberos;
    private final HorarioAtencionRepository horarios;
    private final ReservaRepository reservas;
    private final BarberiaProperties properties;
    private final Clock clock;

    public DisponibilidadService(ServicioRepository servicios, BarberoRepository barberos,
            HorarioAtencionRepository horarios, ReservaRepository reservas, BarberiaProperties properties,
            Clock clock) {
        this.servicios = servicios;
        this.barberos = barberos;
        this.horarios = horarios;
        this.reservas = reservas;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * @param barberoId un barbero puntual, o {@code null} para "sin preferencia" (todo el equipo)
     */
    @Transactional(readOnly = true)
    public Agenda agendaDelDia(LocalDate fecha, String servicioId, String barberoId) {
        Servicio servicio = servicios.findByIdAndActivoTrue(servicioId)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el servicio '" + servicioId + "'."));
        List<Barbero> equipo = barberoId == null
                ? barberos.findByActivoTrueOrderByNombre()
                : List.of(barberos.findByIdAndActivoTrue(barberoId)
                        .orElseThrow(() -> ApiException.noEncontrado("No existe el barbero '" + barberoId + "'.")));

        HorarioAtencion horario = horarios.findById((short) fecha.getDayOfWeek().getValue()).orElse(null);
        if (horario == null) {
            return new Agenda(servicio, equipo, true, List.of(), Map.of());
        }

        LocalDate hoy = LocalDate.now(clock);
        if (fecha.isBefore(hoy)) {
            return new Agenda(servicio, equipo, false, List.of(), Map.of());
        }
        LocalTime noAntesDe = fecha.equals(hoy) ? LocalTime.now(clock) : null;

        Map<String, List<Intervalo>> ocupados = ocupadosPorBarbero(fecha, equipo);
        List<HorarioDisponible> disponibles = CalculadoraDisponibilidad.calcular(horario.getApertura(),
                horario.getCierre(), servicio.getDuracionMin(), properties.intervaloTurnosMin(), noAntesDe,
                ocupados);
        return new Agenda(servicio, equipo, false, disponibles, ocupados);
    }

    private Map<String, List<Intervalo>> ocupadosPorBarbero(LocalDate fecha, List<Barbero> equipo) {
        // LinkedHashMap mantiene el orden del equipo: en un empate se elige al primero.
        Map<String, List<Intervalo>> ocupados = new LinkedHashMap<>();
        equipo.forEach(b -> ocupados.put(b.getId(), new ArrayList<>()));
        List<Reserva> delDia = reservas.findConfirmadasEntre(ocupados.keySet(), fecha.atStartOfDay(),
                fecha.plusDays(1).atStartOfDay());
        for (Reserva r : delDia) {
            ocupados.get(r.getBarbero().getId())
                    .add(new Intervalo(r.getInicio().toLocalTime(), r.getFin().toLocalTime()));
        }
        return ocupados;
    }

    /**
     * La agenda de un día para un servicio.
     *
     * @param cerrado  la barbería no abre ese día
     * @param horarios horarios de inicio con sus barberos libres (vacío si el día ya pasó o está cerrado)
     * @param ocupados turnos tomados por barbero, para elegir a quién asignar
     */
    public record Agenda(Servicio servicio, List<Barbero> equipo, boolean cerrado, List<HorarioDisponible> horarios,
            Map<String, List<Intervalo>> ocupados) {
    }
}
