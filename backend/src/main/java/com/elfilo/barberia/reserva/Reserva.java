package com.elfilo.barberia.reserva;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import com.elfilo.barberia.catalogo.Barbero;
import com.elfilo.barberia.catalogo.Servicio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Un turno reservado. */
@Entity
public class Reserva {

    /**
     * Se usa un UUID en lugar de un número correlativo para que no se pueda
     * adivinar el id de la reserva de otra persona.
     */
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barbero_id")
    private Barbero barbero;

    /** Fecha y hora local del local (sin zona horaria). */
    private LocalDateTime inicio;

    private LocalDateTime fin;

    @Column(name = "nombre_cliente")
    private String nombreCliente;

    private String telefono;

    @Enumerated(EnumType.STRING)
    private EstadoReserva estado;

    @Column(name = "creada_en")
    private Instant creadaEn;

    protected Reserva() {
        // Requerido por JPA.
    }

    public Reserva(Servicio servicio, Barbero barbero, LocalDateTime inicio, String nombreCliente,
            String telefono) {
        this.id = UUID.randomUUID();
        this.servicio = servicio;
        this.barbero = barbero;
        this.inicio = inicio;
        this.fin = inicio.plusMinutes(servicio.getDuracionMin());
        this.nombreCliente = nombreCliente;
        this.telefono = telefono;
        this.estado = EstadoReserva.CONFIRMADA;
        this.creadaEn = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Servicio getServicio() {
        return servicio;
    }

    public Barbero getBarbero() {
        return barbero;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public String getTelefono() {
        return telefono;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }
}
