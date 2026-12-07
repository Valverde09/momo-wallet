package com.inptic.momo.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;

/** S3 : construction sûre d'un Pageable (le tri ne peut porter que sur des champs autorisés). */
public final class Pagination {

    private Pagination() {
    }

    public static Pageable creer(int page, int taille, String tri, String ordre,
                                 Map<String, String> champsAutorises, String champParDefaut) {
        String champ = champsAutorises.getOrDefault(tri == null ? "" : tri, champParDefaut);
        Sort.Direction sens = "asc".equalsIgnoreCase(ordre) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(taille, 1), 50), Sort.by(sens, champ));
    }
}
