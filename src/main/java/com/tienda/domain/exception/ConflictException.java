package com.tienda.domain.exception;

// El dato ya existe o choca con otro (por ejemplo, un correo repetido)
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
