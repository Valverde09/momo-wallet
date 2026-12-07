package com.inptic.momo.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Une tranche du barème : pour un type de transaction et un montant dans [min ; max], frais fixes. */
@Entity
@Table(name = "bareme_frais")
@Getter @Setter @NoArgsConstructor
public class BaremeFrais {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Le type de transaction est obligatoire.")
    @Enumerated(EnumType.STRING)
    @Column(name = "type_transaction", nullable = false, length = 20)
    private TypeTransaction typeTransaction;

    @NotNull(message = "Le montant minimum est obligatoire.")
    @DecimalMin(value = "0", message = "Le montant minimum ne peut pas être négatif.")
    @Column(name = "montant_min", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantMin;

    @NotNull(message = "Le montant maximum est obligatoire.")
    @DecimalMin(value = "0", message = "Le montant maximum ne peut pas être négatif.")
    @Column(name = "montant_max", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantMax;

    @NotNull(message = "Les frais sont obligatoires.")
    @DecimalMin(value = "0", message = "Les frais ne peuvent pas être négatifs.")
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal frais;
}
