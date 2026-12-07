package com.inptic.momo.dto;

import java.math.BigDecimal;

public record StatsAgent(String codeAgent, String numeroCompte, BigDecimal floatDisponible,
                         BigDecimal commissionsDuJour, BigDecimal commissionsDuMois, long nbOperations) {
}
