package com.inptic.momo.exception;

/** Règle R3 : le plafond journalier ne peut pas être dépassé. */
public class PlafondDepasseException extends BusinessException {
    public PlafondDepasseException(String message) {
        super(message);
    }
}
