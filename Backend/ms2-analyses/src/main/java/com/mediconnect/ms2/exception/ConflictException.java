package com.mediconnect.ms2.exception;

/** Action impossible dans l'etat actuel des donnees (renvoie 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
