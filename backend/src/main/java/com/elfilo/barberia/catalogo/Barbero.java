package com.elfilo.barberia.catalogo;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Un barbero del equipo. */
@Entity
public class Barbero {

    @Id
    private String id;

    private String nombre;

    private String especialidad;

    private boolean activo = true;

    protected Barbero() {
        // Requerido por JPA.
    }

    public Barbero(String id, String nombre, String especialidad) {
        this.id = id;
        this.nombre = nombre;
        this.especialidad = especialidad;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getEspecialidad() {
        return especialidad;
    }

    public boolean isActivo() {
        return activo;
    }
}
