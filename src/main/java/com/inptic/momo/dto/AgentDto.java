package com.inptic.momo.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class AgentDto {

    private Long id;

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 80, message = "Le nom ne doit pas dépasser 80 caractères.")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire.")
    @Size(max = 80, message = "Le prénom ne doit pas dépasser 80 caractères.")
    private String prenom;

    @NotBlank(message = "Le numéro de téléphone est obligatoire.")
    @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "Le téléphone doit contenir de 8 à 15 chiffres.")
    private String telephone;

    @Email(message = "L'adresse e-mail n'est pas valide.")
    private String email;

    /** Obligatoire à la création ; à la modification, vide = mot de passe inchangé. */
    @Pattern(regexp = "^$|.{8,}", message = "Le mot de passe doit contenir au moins 8 caractères.")
    private String motDePasse;

    @Size(max = 100, message = "La zone ne doit pas dépasser 100 caractères.")
    private String zone;

    @NotNull(message = "Le taux de commission est obligatoire.")
    @DecimalMin(value = "0", message = "Le taux ne peut pas être négatif.")
    @DecimalMax(value = "100", message = "Le taux ne peut pas dépasser 100 %.")
    private BigDecimal tauxCommission = new BigDecimal("40");
}
