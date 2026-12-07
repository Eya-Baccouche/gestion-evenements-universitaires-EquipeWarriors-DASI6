package com.warriors.planning.exceptions;

/** Regle metier violee : HTTP 400. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
