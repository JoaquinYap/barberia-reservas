package com.elfilo.barberia.reserva;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.elfilo.barberia.TestcontainersConfig;
import com.elfilo.barberia.catalogo.BarberoRepository;
import com.elfilo.barberia.catalogo.ServicioRepository;
import com.elfilo.barberia.error.ApiException;

/**
 * Tests de integración: levantan la aplicación completa contra un PostgreSQL
 * real y la usan como lo haría el frontend, por HTTP.
 * Fecha fija: miércoles 9/12/2026, 9:00 (ver {@link TestcontainersConfig}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class ReservaApiTest {

    /** Jueves: abre de 10 a 19. */
    private static final String JUEVES = "2026-12-10";
    /** Domingo: cerrado. */
    private static final String DOMINGO = "2026-12-13";

    @Autowired
    MockMvc mvc;

    @Autowired
    ReservaRepository reservas;

    @Autowired
    ReservaService reservaService;

    @Autowired
    ServicioRepository servicios;

    @Autowired
    BarberoRepository barberos;

    @BeforeEach
    void limpiar() {
        reservas.deleteAll();
    }

    private ResultActions reservar(String servicio, String barbero, String fecha, String hora) throws Exception {
        String barberoJson = barbero == null ? "null" : "\"" + barbero + "\"";
        String json = """
                {"servicioId": "%s", "barberoId": %s, "fecha": "%s", "hora": "%s",
                 "nombreCliente": "Juan Pérez", "telefono": "261 555-1234"}
                """.formatted(servicio, barberoJson, fecha, hora);
        return mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void devuelveElCatalogo() throws Exception {
        mvc.perform(get("/api/servicios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].id").value("barba"));
        mvc.perform(get("/api/barberos"))
                .andExpect(jsonPath("$[*].nombre").value(org.hamcrest.Matchers.contains("Bruno", "Lucas", "Mateo")));
        mvc.perform(get("/api/horarios"))
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[4].cierre").value("20:00"));
    }

    @Test
    void muestraLosHorariosDelDia() throws Exception {
        mvc.perform(get("/api/disponibilidad").param("fecha", JUEVES).param("servicioId", "corte"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cerrado").value(false))
                // De 10:00 a 18:30, cada media hora.
                .andExpect(jsonPath("$.horarios", hasSize(18)))
                .andExpect(jsonPath("$.horarios[0].hora").value("10:00"))
                .andExpect(jsonPath("$.horarios[0].barberosLibres", hasSize(3)));
    }

    @Test
    void elDomingoEstaCerrado() throws Exception {
        mvc.perform(get("/api/disponibilidad").param("fecha", DOMINGO).param("servicioId", "corte"))
                .andExpect(jsonPath("$.cerrado").value(true))
                .andExpect(jsonPath("$.horarios", hasSize(0)));
    }

    @Test
    void reservaYElHorarioQuedaOcupado() throws Exception {
        reservar("corte-barba", "mateo", JUEVES, "10:00")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.barberoNombre").value("Mateo"))
                .andExpect(jsonPath("$.horaFin").value("11:00"))
                .andExpect(jsonPath("$.precio").value(18000));

        // El turno de 10:00 a 11:00 bloquea 10:00 y 10:30 para Mateo.
        mvc.perform(get("/api/disponibilidad").param("fecha", JUEVES).param("servicioId", "corte")
                .param("barberoId", "mateo"))
                .andExpect(jsonPath("$.horarios[0].disponible").value(false))
                .andExpect(jsonPath("$.horarios[1].disponible").value(false))
                .andExpect(jsonPath("$.horarios[2].disponible").value(true));
    }

    @Test
    void noPermiteReservarUnHorarioOcupado() throws Exception {
        reservar("corte", "lucas", JUEVES, "15:00").andExpect(status().isCreated());

        reservar("barba", "lucas", JUEVES, "15:00")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ese horario se acaba de ocupar. Elegí otro, por favor."));
    }

    @Test
    void sinPreferenciaReparteLosTurnosEntreElEquipo() throws Exception {
        reservar("corte", null, JUEVES, "10:00").andExpect(jsonPath("$.barberoId").value("bruno"));
        reservar("corte", null, JUEVES, "10:00").andExpect(jsonPath("$.barberoId").value("lucas"));
        reservar("corte", null, JUEVES, "10:00").andExpect(jsonPath("$.barberoId").value("mateo"));
        // Con los tres ocupados, el horario ya no está disponible.
        reservar("corte", null, JUEVES, "10:00").andExpect(status().isConflict());
    }

    @Test
    void rechazaHorariosFueraDeAtencionOPasados() throws Exception {
        // Un servicio de 60 minutos a las 18:30 terminaría después del cierre (19:00).
        reservar("corte-barba", "mateo", JUEVES, "18:30").andExpect(status().isUnprocessableContent());
        // Un horario que no cae en el intervalo de media hora.
        reservar("corte", "mateo", JUEVES, "10:15").andExpect(status().isUnprocessableContent());
        // Hoy es miércoles a las 9:00: las 8:30 ya pasaron.
        reservar("corte", "mateo", "2026-12-09", "08:30").andExpect(status().isUnprocessableContent());
        // Domingo cerrado.
        reservar("corte", "mateo", DOMINGO, "10:00")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("La barbería está cerrada ese día."));
    }

    @Test
    void validaLosDatosDelFormulario() throws Exception {
        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content("""
                {"servicioId": "corte", "fecha": "2026-12-10", "hora": "10:00", "nombreCliente": " ",
                 "telefono": "llamame"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombreCliente").value("Ingresá tu nombre."))
                .andExpect(jsonPath("$.errores.telefono").exists());
    }

    @Test
    void servicioOBarberoInexistenteDa404() throws Exception {
        reservar("depilacion", "mateo", JUEVES, "10:00").andExpect(status().isNotFound());
        reservar("corte", "carlos", JUEVES, "10:00").andExpect(status().isNotFound());
    }

    @Test
    void dosPersonasReservandoElMismoTurnoALaVezSoloUnaLoConsigue() throws Exception {
        NuevaReservaRequest pedido = new NuevaReservaRequest("corte", "mateo", LocalDate.parse(JUEVES),
                LocalTime.of(12, 0), "Cliente", null);
        int intentos = 8;
        CountDownLatch largada = new CountDownLatch(1);

        try (ExecutorService hilos = Executors.newFixedThreadPool(intentos)) {
            List<Future<Boolean>> resultados = java.util.stream.IntStream.range(0, intentos)
                    .mapToObj(i -> hilos.submit(() -> {
                        largada.await();
                        try {
                            reservaService.crear(pedido);
                            return true;
                        } catch (ApiException e) {
                            return false;
                        }
                    }))
                    .toList();
            largada.countDown();

            long exitosas = 0;
            for (Future<Boolean> r : resultados) {
                if (r.get()) {
                    exitosas++;
                }
            }
            assertThat(exitosas).isEqualTo(1);
        }
        assertThat(reservas.count()).isEqualTo(1);
    }

    @Test
    void laBaseDeDatosRechazaTurnosSuperpuestosAunqueSeSalteeElServicio() {
        var corte = servicios.findById("corte").orElseThrow();
        var bruno = barberos.findById("bruno").orElseThrow();
        reservas.saveAndFlush(new Reserva(corte, bruno, LocalDateTime.of(2026, 12, 10, 16, 0), "Ana", null));

        assertThatThrownBy(() -> reservas.saveAndFlush(
                new Reserva(corte, bruno, LocalDateTime.of(2026, 12, 10, 16, 15), "Beto", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
