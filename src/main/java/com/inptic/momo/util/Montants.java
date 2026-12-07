package com.inptic.momo.util;

import java.math.BigDecimal;
import java.util.Locale;

public final class Montants {

    private Montants() {
    }

    /** Formate un montant en FCFA, sans décimales, séparateur de milliers français. */
    public static String formater(BigDecimal montant) {
        BigDecimal valeur = montant == null ? BigDecimal.ZERO : montant;
        return String.format(Locale.FRANCE, "%,.0f", valeur) + " FCFA";
    }
}
