package com.elfilo.barberia.catalogo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BarberoRepository extends JpaRepository<Barbero, String> {

    List<Barbero> findByActivoTrueOrderByNombre();

    Optional<Barbero> findByIdAndActivoTrue(String id);
}
