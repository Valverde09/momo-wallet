package com.inptic.momo.dto;

import java.math.BigDecimal;

public record StatsAdmin(long nbClients, long nbAgents, long nbComptesBloques,
                         BigDecimal volumeTotal, BigDecimal fraisPercus, long transactionsDuJour) {
}
