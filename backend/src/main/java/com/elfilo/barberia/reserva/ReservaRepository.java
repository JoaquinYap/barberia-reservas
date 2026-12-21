package com.elfilo.barberia.reserva;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaRepository extends JpaRepository<Reserva, UUID> {

    /** Reservas confirmadas de esos barberos que se pisan con la franja [desde, hasta). */
    @Query("""
            select r from Reserva r
            where r.estado = com.elfilo.barberia.reserva.EstadoReserva.CONFIRMADA
              and r.barbero.id in :barberos
              and r.inicio < :hasta
              and r.fin > :desde
            order by r.inicio
            """)
    List<Reserva> findConfirmadasEntre(@Param("barberos") Collection<String> barberos,
            @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
