package com.inptic.momo.exception;

/** Violation d'une règle de gestion : le message est affiché tel quel à l'utilisateur. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
