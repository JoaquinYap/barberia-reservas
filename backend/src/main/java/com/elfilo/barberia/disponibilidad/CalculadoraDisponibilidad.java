package com.elfilo.barberia.disponibilidad;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Lógica pura de disponibilidad: no accede a la base de datos ni al reloj.
 * Recibe todo lo que necesita como parámetro, así que se puede probar con
 * tests unitarios simples. Es la misma lógica que tenía el frontend en
 * {@code src/lib/availability.ts}, ahora del lado del servidor.
 */
public final class CalculadoraDisponibilidad {

    private CalculadoraDisponibilidad() {
    }

    /**
     * Todos los horarios de inicio del día con los barberos libres en cada uno.
     * Un turno solo se ofrece si entra completo dentro del horario de atención.
     *
     * @param apertura           hora de apertura
     * @param cierre             hora de cierre (el turno tiene que terminar antes o justo a esta hora)
     * @param duracionMin        duración del servicio en minutos
     * @param pasoMin            cada cuántos minutos puede empezar un turno
     * @param noAntesDe          si no es null, se descartan los horarios anteriores (para "hoy")
     * @param ocupadosPorBarbero turnos ya tomados de cada barbero; el orden del mapa se respeta
     */
    public static List<HorarioDisponible> calcular(LocalTime apertura, LocalTime cierre, int duracionMin,
            int pasoMin, LocalTime noAntesDe, Map<String, List<Intervalo>> ocupadosPorBarbero) {
        if (duracionMin <= 0 || pasoMin <= 0) {
            return List.of();
        }
        // Se trabaja en minutos desde la medianoche para no tener problemas
        // con LocalTime, que "da la vuelta" al pasar las 23:59.
        int abre = minutos(apertura);
        int cierra = minutos(cierre);
        int minimo = noAntesDe == null ? 0 : minutos(noAntesDe);

        List<HorarioDisponible> horarios = new ArrayList<>();
        for (int inicio = abre; inicio + duracionMin <= cierra; inicio += pasoMin) {
            if (inicio < minimo) {
                continue;
            }
            Intervalo candidato = new Intervalo(hora(inicio), hora(inicio + duracionMin));
            List<String> libres = ocupadosPorBarbero.entrySet().stream()
                    .filter(e -> e.getValue().stream().noneMatch(candidato::seSuperponeCon))
                    .map(Map.Entry::getKey)
                    .toList();
            horarios.add(new HorarioDisponible(candidato.inicio(), libres));
        }
        return horarios;
    }

    /**
     * Para reservas "sin preferencia": elige al barbero libre con menos turnos
     * ese día, para repartir el trabajo. Si empatan, el primero de la lista.
     */
    public static Optional<String> elegirBarbero(List<String> libres, Map<String, List<Intervalo>> ocupadosPorBarbero) {
        String elegido = null;
        int menosTurnos = Integer.MAX_VALUE;
        for (String barbero : libres) {
            int turnos = ocupadosPorBarbero.getOrDefault(barbero, List.of()).size();
            if (turnos < menosTurnos) {
                elegido = barbero;
                menosTurnos = turnos;
            }
        }
        return Optional.ofNullable(elegido);
    }

    private static int minutos(LocalTime hora) {
        return hora.getHour() * 60 + hora.getMinute();
    }

    private static LocalTime hora(int minutos) {
        return LocalTime.of(minutos / 60, minutos % 60);
    }
}
