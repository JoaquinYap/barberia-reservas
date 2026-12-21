package com.elfilo.barberia.catalogo;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Horario de atención de un día de la semana. Los días sin registro están
 * cerrados.
 */
@Entity
@Table(name = "horario_atencion")
public class HorarioAtencion {

    /** Día de la semana según ISO: 1 = lunes … 7 = domingo. */
    @Id
    @Column(name = "dia_semana")
    private short diaSemana;

    private LocalTime apertura;

    private LocalTime cierre;

    protected HorarioAtencion() {
        // Requerido por JPA.
    }

    public DayOfWeek getDia() {
        return DayOfWeek.of(diaSemana);
    }

    public LocalTime getApertura() {
        return apertura;
    }

    public LocalTime getCierre() {
        return cierre;
    }
}
