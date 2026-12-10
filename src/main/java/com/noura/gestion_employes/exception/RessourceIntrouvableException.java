package com.noura.gestion_employes.exception;

/**
 * Levée lorsqu'une ressource demandée (employé, enfant, ...) n'existe pas en base.
 * Interceptée par {@link GlobalExceptionHandler}.
 */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
