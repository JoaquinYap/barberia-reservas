package com.elfilo.barberia.catalogo;

import java.time.LocalTime;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.annotation.JsonFormat;

/** Datos públicos del negocio: servicios, barberos y horarios de atención. */
@RestController
@RequestMapping("/api")
public class CatalogoController {

    private final ServicioRepository servicios;
    private final BarberoRepository barberos;
    private final HorarioAtencionRepository horarios;

    public CatalogoController(ServicioRepository servicios, BarberoRepository barberos,
            HorarioAtencionRepository horarios) {
        this.servicios = servicios;
        this.barberos = barberos;
        this.horarios = horarios;
    }

    @GetMapping("/servicios")
    public List<ServicioDto> servicios() {
        return servicios.findByActivoTrueOrderByDuracionMinAscNombreAsc().stream()
                .map(s -> new ServicioDto(s.getId(), s.getNombre(), s.getDescripcion(), s.getDuracionMin(),
                        s.getPrecio()))
                .toList();
    }

    @GetMapping("/barberos")
    public List<BarberoDto> barberos() {
        return barberos.findByActivoTrueOrderByNombre().stream()
                .map(b -> new BarberoDto(b.getId(), b.getNombre(), b.getEspecialidad()))
                .toList();
    }

    @GetMapping("/horarios")
    public List<HorarioDto> horarios() {
        return horarios.findAllByOrderByDiaSemana().stream()
                .map(h -> new HorarioDto(h.getDia().getValue(), h.getApertura(), h.getCierre()))
                .toList();
    }

    public record ServicioDto(String id, String nombre, String descripcion, int duracionMin, int precio) {
    }

    public record BarberoDto(String id, String nombre, String especialidad) {
    }

    /** {@code diaSemana}: 1 = lunes … 7 = domingo. Los días que no aparecen están cerrados. */
    public record HorarioDto(
            int diaSemana,
            @JsonFormat(pattern = "HH:mm") LocalTime apertura,
            @JsonFormat(pattern = "HH:mm") LocalTime cierre) {
    }
}
