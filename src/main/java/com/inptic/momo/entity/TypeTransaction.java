package com.inptic.momo.entity;

import java.util.List;

public enum TypeTransaction {
    DEPOT("Dépôt"), RETRAIT("Retrait"), TRANSFERT("Transfert"), APPROVISIONNEMENT("Approvisionnement agent");

    private final String libelle;

    TypeTransaction(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }

    /** Types soumis au barème de frais et aux plafonds (hors approvisionnement interne). */
    public static List<TypeTransaction> operationsClient() {
        return List.of(DEPOT, RETRAIT, TRANSFERT);
    }
}
