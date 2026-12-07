package com.inptic.momo.dto;

import com.inptic.momo.entity.Agent;
import com.inptic.momo.entity.Compte;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Un agent avec son compte (float) pour l'affichage de la liste d'administration. */
@Getter
@AllArgsConstructor
public class AgentVue {
    private final Agent agent;
    private final Compte compte;
}
