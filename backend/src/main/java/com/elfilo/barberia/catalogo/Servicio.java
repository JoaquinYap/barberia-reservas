package com.elfilo.barberia.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Un servicio que ofrece la barbería (corte, barba, etc.). */
@Entity
public class Servicio {

    @Id
    private String id;

    private String nombre;

    private String descripcion;

    @Column(name = "duracion_min")
    private int duracionMin;

    /** Precio en pesos, sin decimales. */
    private int precio;

    private boolean activo = true;

    protected Servicio() {
        // Requerido por JPA.
    }

    public Servicio(String id, String nombre, String descripcion, int duracionMin, int precio) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.duracionMin = duracionMin;
        this.precio = precio;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getDuracionMin() {
        return duracionMin;
    }

    public int getPrecio() {
        return precio;
    }

    public boolean isActivo() {
        return activo;
    }
}
