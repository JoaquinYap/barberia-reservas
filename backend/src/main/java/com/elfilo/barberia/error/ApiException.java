package com.elfilo.barberia.error;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio que se devuelve al cliente con un código HTTP y un mensaje
 * pensado para mostrarse al usuario.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String titulo;

    public ApiException(HttpStatus status, String titulo, String mensaje) {
        super(mensaje);
        this.status = status;
        this.titulo = titulo;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getTitulo() {
        return titulo;
    }

    /** 404: lo pedido no existe (o está dado de baja). */
    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, "No encontrado", mensaje);
    }

    /** 409: el pedido es válido pero choca con el estado actual (por ejemplo, horario ya ocupado). */
    public static ApiException conflicto(String mensaje) {
        return new ApiException(HttpStatus.CONFLICT, "Conflicto", mensaje);
    }

    /** 422: los datos tienen el formato correcto pero no cumplen una regla del negocio. */
    public static ApiException reglaDeNegocio(String mensaje) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "Pedido no válido", mensaje);
    }
}
