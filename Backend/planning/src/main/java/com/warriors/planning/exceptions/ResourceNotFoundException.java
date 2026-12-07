package com.warriors.planning.exceptions;

/** Ressource introuvable : HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
