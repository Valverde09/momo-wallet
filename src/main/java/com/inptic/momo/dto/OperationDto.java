package com.inptic.momo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** Formulaire commun : dépôt, retrait, transfert et approvisionnement d'un agent. */
@Getter @Setter
public class OperationDto {

    @NotBlank(message = "Le numéro de compte est obligatoire.")
    private String numeroCompte;

    @NotNull(message = "Le montant est obligatoire.")
    @DecimalMin(value = "1", message = "Le montant doit être supérieur ou égal à 1 FCFA.")
    @Digits(integer = 12, fraction = 2, message = "Le montant est trop grand ou comporte trop de décimales.")
    private BigDecimal montant;

    /** Clé d'idempotence générée à l'ouverture du formulaire : un double clic ne crée qu'une transaction. */
    @NotBlank(message = "Clé de transaction manquante, rechargez la page.")
    private String cle = UUID.randomUUID().toString();
}
