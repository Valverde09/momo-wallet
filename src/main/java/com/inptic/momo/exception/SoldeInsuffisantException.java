package com.inptic.momo.exception;

/** Règle R2 : le solde ne peut jamais être négatif. */
public class SoldeInsuffisantException extends BusinessException {
    public SoldeInsuffisantException(String message) {
        super(message);
    }
}
