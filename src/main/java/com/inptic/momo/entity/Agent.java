package com.inptic.momo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "agents")
@Getter @Setter @NoArgsConstructor
public class Agent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code_agent", nullable = false, unique = true, length = 20)
    private String codeAgent;

    @Column(length = 100)
    private String zone;

    /** Part des frais de transaction reversée à l agent, en pourcentage (40 = 40 %). */
    @Column(name = "taux_commission", nullable = false, precision = 5, scale = 2)
    private BigDecimal tauxCommission = new BigDecimal("40.00");

    @OneToOne
    @JoinColumn(name = "utilisateur_id", nullable = false, unique = true)
    private Utilisateur utilisateur;
}
