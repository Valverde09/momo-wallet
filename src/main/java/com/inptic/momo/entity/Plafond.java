package com.inptic.momo.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Plafond journalier cumulé par type de compte et par type de transaction. */
@Entity
@Table(name = "plafonds", uniqueConstraints =
        @UniqueConstraint(columnNames = {"type_compte", "type_transaction"}))
@Getter @Setter @NoArgsConstructor
public class Plafond {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Le type de compte est obligatoire.")
    @Enumerated(EnumType.STRING)
    @Column(name = "type_compte", nullable = false, length = 10)
    private TypeCompte typeCompte;

    @NotNull(message = "Le type de transaction est obligatoire.")
    @Enumerated(EnumType.STRING)
    @Column(name = "type_transaction", nullable = false, length = 20)
    private TypeTransaction typeTransaction;

    @NotNull(message = "Le plafond journalier est obligatoire.")
    @DecimalMin(value = "1", message = "Le plafond doit être strictement positif.")
    @Column(name = "montant_journalier", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantJournalier;
}
