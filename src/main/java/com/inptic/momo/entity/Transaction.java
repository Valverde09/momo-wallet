package com.inptic.momo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_tx_date", columnList = "date_transaction"),
        @Index(name = "idx_tx_source", columnList = "compte_source_id"),
        @Index(name = "idx_tx_dest", columnList = "compte_destination_id")
})
@Getter @Setter @NoArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    /** Clé d idempotence : empêche le double envoi d une même transaction (extension E2). */
    @Column(name = "cle_idempotence", nullable = false, unique = true, length = 64)
    private String cleIdempotence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeTransaction type;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal montant;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal frais = BigDecimal.ZERO;

    @Column(name = "commission_agent", nullable = false, precision = 15, scale = 2)
    private BigDecimal commissionAgent = BigDecimal.ZERO;

    /** Compte débité (dépôt : float de l agent ; retrait et transfert : compte du client). */
    @ManyToOne(optional = false)
    @JoinColumn(name = "compte_source_id")
    private Compte compteSource;

    /** Compte crédité (dépôt : client ; retrait : agent ; transfert : bénéficiaire). */
    @ManyToOne(optional = false)
    @JoinColumn(name = "compte_destination_id")
    private Compte compteDestination;

    @ManyToOne
    @JoinColumn(name = "agent_id")
    private Agent agent;

    @Column(name = "date_transaction", nullable = false)
    private LocalDateTime dateTransaction = LocalDateTime.now();

    /** Variation du solde (signée) de ce compte du fait de la transaction, pour l affichage de l historique. */
    public BigDecimal impactSur(Long compteId) {
        boolean estSource = compteSource != null && compteSource.getId().equals(compteId);
        if (estSource) {
            boolean fraisInclus = type == TypeTransaction.RETRAIT || type == TypeTransaction.TRANSFERT;
            return (fraisInclus ? montant.add(frais) : montant).negate();
        }
        return type == TypeTransaction.DEPOT ? montant.subtract(frais) : montant;
    }
}
