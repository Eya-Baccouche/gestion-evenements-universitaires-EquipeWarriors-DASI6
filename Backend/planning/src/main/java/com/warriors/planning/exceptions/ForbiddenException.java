package com.warriors.planning.exceptions;

/** Action interdite pour ce role ou cet utilisateur : HTTP 403. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
