package com.warriors.planning.exceptions;

/**
 * Levée quand un microservice distant (ex: Événements) répond avec une erreur inattendue
 * qui n'est ni un 404 ni un fallback. Traduite en 503 Service Unavailable par le GlobalExceptionHandler.
 */
public class ServiceIndisponibleException extends RuntimeException {
    public ServiceIndisponibleException(String message) {
        super(message);
    }
}
