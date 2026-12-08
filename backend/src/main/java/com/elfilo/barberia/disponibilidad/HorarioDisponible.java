package com.elfilo.barberia.disponibilidad;

import java.time.LocalTime;
import java.util.List;

/**
 * Un horario de inicio posible del día y los barberos que están libres en él.
 * Si la lista está vacía, el horario está ocupado.
 */
public record HorarioDisponible(LocalTime hora, List<String> barberosLibres) {

    public boolean disponible() {
        return !barberosLibres.isEmpty();
    }
}
