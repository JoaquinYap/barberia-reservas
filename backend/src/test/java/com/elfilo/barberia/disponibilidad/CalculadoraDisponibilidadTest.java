package com.elfilo.barberia.disponibilidad;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Tests unitarios: no levantan Spring ni base de datos, corren en milisegundos. */
class CalculadoraDisponibilidadTest {

    private static final LocalTime DIEZ = LocalTime.of(10, 0);
    private static final LocalTime CATORCE = LocalTime.of(14, 0);

    private static Intervalo intervalo(String inicio, String fin) {
        return new Intervalo(LocalTime.parse(inicio), LocalTime.parse(fin));
    }

    private static Map<String, List<Intervalo>> sinTurnos(String... barberos) {
        Map<String, List<Intervalo>> mapa = new LinkedHashMap<>();
        for (String b : barberos) {
            mapa.put(b, List.of());
        }
        return mapa;
    }

    private static List<LocalTime> horas(List<HorarioDisponible> horarios) {
        return horarios.stream().map(HorarioDisponible::hora).toList();
    }

    @Test
    void elTurnoTieneQueEntrarCompletoAntesDelCierre() {
        var horarios = CalculadoraDisponibilidad.calcular(DIEZ, CATORCE, 60, 30, null, sinTurnos("mateo"));

        // Un servicio de 60 minutos con cierre a las 14:00 puede empezar como muy tarde a las 13:00.
        assertThat(horas(horarios)).first().isEqualTo(DIEZ);
        assertThat(horas(horarios)).last().isEqualTo(LocalTime.of(13, 0));
        assertThat(horarios).hasSize(7);
    }

    @Test
    void unTurnoOcupadoBloqueaLosHorariosQueSePisan() {
        var ocupados = Map.of("mateo", List.of(intervalo("11:00", "11:30")));

        var horarios = CalculadoraDisponibilidad.calcular(DIEZ, CATORCE, 60, 30, null, ocupados);

        // 10:30-11:30 y 11:00-12:00 pisan el turno de 11:00; 10:00-11:00 y 11:30-12:30 no.
        assertThat(horarios).filteredOn(h -> !h.disponible()).extracting(HorarioDisponible::hora)
                .containsExactly(LocalTime.of(10, 30), LocalTime.of(11, 0));
    }

    @Test
    void turnosQueSoloSeTocanNoSePisan() {
        assertThat(intervalo("10:00", "10:30").seSuperponeCon(intervalo("10:30", "11:00"))).isFalse();
        assertThat(intervalo("10:00", "10:31").seSuperponeCon(intervalo("10:30", "11:00"))).isTrue();
    }

    @Test
    void paraHoyNoOfreceHorariosQueYaPasaron() {
        var horarios = CalculadoraDisponibilidad.calcular(DIEZ, CATORCE, 30, 30, LocalTime.of(12, 10),
                sinTurnos("mateo"));

        assertThat(horas(horarios)).containsExactly(LocalTime.of(12, 30), LocalTime.of(13, 0),
                LocalTime.of(13, 30));
    }

    @Test
    void sinPreferenciaUnHorarioSigueLibreMientrasQuedeAlgunBarbero() {
        Map<String, List<Intervalo>> ocupados = new LinkedHashMap<>();
        ocupados.put("mateo", List.of(intervalo("10:00", "10:30")));
        ocupados.put("lucas", List.of());

        var diez = CalculadoraDisponibilidad.calcular(DIEZ, CATORCE, 30, 30, null, ocupados).getFirst();

        assertThat(diez.disponible()).isTrue();
        assertThat(diez.barberosLibres()).containsExactly("lucas");
    }

    @Test
    void eligeAlBarberoConMenosTurnosYEnEmpateAlPrimero() {
        Map<String, List<Intervalo>> ocupados = new LinkedHashMap<>();
        ocupados.put("mateo", List.of(intervalo("10:00", "10:30"), intervalo("11:00", "11:30")));
        ocupados.put("lucas", List.of(intervalo("12:00", "12:30")));
        ocupados.put("bruno", List.of(intervalo("13:00", "13:30")));

        assertThat(CalculadoraDisponibilidad.elegirBarbero(List.of("mateo", "lucas", "bruno"), ocupados))
                .contains("lucas");
        assertThat(CalculadoraDisponibilidad.elegirBarbero(List.of(), ocupados)).isEmpty();
    }
}
