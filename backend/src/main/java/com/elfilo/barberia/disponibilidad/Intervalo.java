package com.elfilo.barberia.disponibilidad;

import java.time.LocalTime;

/** Franja horaria de un día: [inicio, fin). El fin no se incluye. */
public record Intervalo(LocalTime inicio, LocalTime fin) {

    /**
     * Dos franjas se pisan si cada una empieza antes de que termine la otra.
     * Un turno de 10:00 a 10:30 y otro de 10:30 a 11:00 no se pisan.
     */
    public boolean seSuperponeCon(Intervalo otro) {
        return inicio.isBefore(otro.fin) && otro.inicio.isBefore(fin);
    }
}
