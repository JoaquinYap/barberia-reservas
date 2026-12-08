package com.elfilo.barberia.disponibilidad;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.annotation.JsonFormat;

@RestController
@RequestMapping("/api/disponibilidad")
public class DisponibilidadController {

    private final DisponibilidadService disponibilidad;

    public DisponibilidadController(DisponibilidadService disponibilidad) {
        this.disponibilidad = disponibilidad;
    }

    /**
     * Horarios de un día para un servicio. Ejemplo:
     * {@code GET /api/disponibilidad?fecha=2026-12-10&servicioId=corte&barberoId=mateo}.
     * Sin {@code barberoId} se consulta a todo el equipo ("sin preferencia").
     */
    @GetMapping
    public DisponibilidadDto consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam String servicioId,
            @RequestParam(required = false) String barberoId) {
        DisponibilidadService.Agenda agenda = disponibilidad.agendaDelDia(fecha, servicioId, barberoId);
        List<HorarioDto> horarios = agenda.horarios().stream()
                .map(h -> new HorarioDto(h.hora(), h.disponible(), h.barberosLibres()))
                .toList();
        return new DisponibilidadDto(fecha, agenda.servicio().getId(), agenda.servicio().getDuracionMin(),
                agenda.cerrado(), horarios);
    }

    public record DisponibilidadDto(LocalDate fecha, String servicioId, int duracionMin, boolean cerrado,
            List<HorarioDto> horarios) {
    }

    public record HorarioDto(@JsonFormat(pattern = "HH:mm") LocalTime hora, boolean disponible,
            List<String> barberosLibres) {
    }
}
