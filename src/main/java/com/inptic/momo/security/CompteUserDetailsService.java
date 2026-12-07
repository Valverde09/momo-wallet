package com.inptic.momo.security;

import com.inptic.momo.entity.Utilisateur;
import com.inptic.momo.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Charge l'utilisateur par numéro de téléphone ; un compte désactivé ne peut pas se connecter. */
@Service
@RequiredArgsConstructor
public class CompteUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    @Override
    public UserDetails loadUserByUsername(String telephone) throws UsernameNotFoundException {
        Utilisateur u = utilisateurRepository.findByTelephone(telephone.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur inconnu : " + telephone));
        return User.withUsername(u.getTelephone())
                .password(u.getMotDePasse())
                .roles(u.getRole().name())
                .disabled(!u.isActif())
                .build();
    }
}
