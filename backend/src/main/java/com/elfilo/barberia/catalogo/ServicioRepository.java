package com.elfilo.barberia.catalogo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data genera la implementación a partir del nombre de cada método:
 * {@code findByActivoTrueOrderByDuracionMinAscNombreAsc} se traduce a
 * "WHERE activo = true ORDER BY duracion_min, nombre".
 */
public interface ServicioRepository extends JpaRepository<Servicio, String> {

    List<Servicio> findByActivoTrueOrderByDuracionMinAscNombreAsc();

    Optional<Servicio> findByIdAndActivoTrue(String id);
}
