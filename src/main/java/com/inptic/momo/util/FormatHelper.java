package com.inptic.momo.util;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Formats d'affichage utilisables dans les vues : ${@fmt.montant(x)}. */
@Component("fmt")
public class FormatHelper {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public String montant(BigDecimal valeur) {
        return Montants.formater(valeur);
    }

    /** Montant précédé de + ou − selon le signe. */
    public String signe(BigDecimal valeur) {
        return (valeur.signum() >= 0 ? "+ " : "\u2212 ") + Montants.formater(valeur.abs());
    }

    public String date(LocalDateTime date) {
        return date == null ? "" : date.format(HEURE);
    }

    public String jour(LocalDate date) {
        return date == null ? "" : date.format(JOUR);
    }
}
