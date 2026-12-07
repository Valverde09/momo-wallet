package com.inptic.momo.service;

import com.inptic.momo.entity.JournalAction;
import com.inptic.momo.repository.JournalActionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** S8 : journalisation des actions importantes (qui, quoi, quand), en base et dans les logs. */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final JournalActionRepository journalRepository;

    public void enregistrer(String action, String details) {
        String auteur = auteurCourant();
        JournalAction journal = new JournalAction();
        journal.setAuteur(auteur);
        journal.setAction(action);
        journal.setDetails(details != null && details.length() > 500 ? details.substring(0, 500) : details);
        journalRepository.save(journal);
        log.info("[AUDIT] {} - {} - {}", auteur, action, details);
    }

    public Page<JournalAction> lister(Pageable pageable) {
        return journalRepository.findAllByOrderByDateActionDesc(pageable);
    }

    private String auteurCourant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return "SYSTEME";
        }
        return auth.getName();
    }
}
