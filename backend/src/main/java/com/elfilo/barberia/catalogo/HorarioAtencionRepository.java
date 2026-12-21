package com.elfilo.barberia.catalogo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HorarioAtencionRepository extends JpaRepository<HorarioAtencion, Short> {

    List<HorarioAtencion> findAllByOrderByDiaSemana();
}
