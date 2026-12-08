package com.elfilo.barberia.reserva;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService reservas;

    public ReservaController(ReservaService reservas) {
        this.reservas = reservas;
    }

    /** Crea una reserva. Responde 201 con la reserva y su ubicación en el header Location. */
    @PostMapping
    public ResponseEntity<ReservaDto> crear(@Valid @RequestBody NuevaReservaRequest pedido) {
        ReservaDto creada = reservas.crear(pedido);
        return ResponseEntity.created(URI.create("/api/reservas/" + creada.id())).body(creada);
    }

    @GetMapping("/{id}")
    public ReservaDto buscar(@PathVariable UUID id) {
        return reservas.buscar(id);
    }
}
