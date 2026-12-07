package com.inptic.momo.exception;

/** Opération refusée car un compte est bloqué (F7). */
public class CompteBloqueException extends BusinessException {
    public CompteBloqueException(String message) {
        super(message);
    }
}
