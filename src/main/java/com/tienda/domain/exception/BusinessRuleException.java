package com.tienda.domain.exception;

// Una regla del negocio no se cumple (datos inválidos, sin existencias...)
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
