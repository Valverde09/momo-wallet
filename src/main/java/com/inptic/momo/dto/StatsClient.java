package com.inptic.momo.dto;

import java.math.BigDecimal;

/** plafondTransfertRestant vaut null quand aucun plafond n'est défini pour les transferts. */
public record StatsClient(String numeroCompte, BigDecimal solde, boolean bloque,
                          BigDecimal transfertsDuJour, BigDecimal plafondTransfertRestant) {
}
