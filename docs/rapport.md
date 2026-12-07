# Rapport de projet — Portefeuille électronique (simulation de mobile money)

INPTIC · Licence 2 Génie Informatique · Module « Framework Java » · Année 2025–2026
Thème 12 · Projet individuel · Étudiant : _à compléter_ · Enseignant : M. ROGUET DE NDONG Clive Lybeyrt

## 1. Introduction
**Contexte.** Une start-up gabonaise souhaite prototyper un service de monnaie mobile : dépôts et retraits chez des agents, transferts entre clients, frais de transaction.
**Problématique.** Comment garantir qu'une opération d'argent soit fiable (jamais de solde négatif, jamais de perte en cas d'erreur ou de double envoi) tout en appliquant des frais, des plafonds et des commissions ?
**Objectifs.** Réaliser une application web Spring Boot en couches, sécurisée par rôles, dont toutes les opérations sont atomiques et tracées.

## 2. Analyse des besoins
**Acteurs.** Client (transferts, solde, relevé) · Agent (dépôts, retraits, commissions) · Administrateur (barème de frais, plafonds, blocage de comptes, agents, approvisionnement).

**Fonctionnalités** : F1 comptes · F2 dépôt/retrait · F3 transfert · F4 historique et relevé · F5 barème de frais · F6 plafonds · F7 blocage · F8 commissions.
**Règles de gestion** : R1 transaction atomique · R2 solde jamais négatif · R3 plafond journalier non dépassable.
**Règles complémentaires décidées** : frais fixes par tranche de montant ; commission de l'agent = part (%) des frais ; un compte ne se supprime pas (traçabilité), il se bloque ; approvisionnement du float d'un agent depuis un compte système de l'administrateur ; clé d'idempotence contre le double envoi (E2).

## 3. Conception
**Modèle conceptuel / relationnel (7 tables)**
```
utilisateurs (id, nom, prenom, telephone UNIQUE, email, mot_de_passe, role, actif, date_creation)
comptes      (id, numero UNIQUE, solde, type {CLIENT|AGENT|SYSTEME}, bloque, #utilisateur_id UNIQUE, date_creation)
agents       (id, code_agent UNIQUE, zone, taux_commission, #utilisateur_id UNIQUE)
transactions (id, reference UNIQUE, cle_idempotence UNIQUE, type, montant, frais, commission_agent,
              #compte_source_id, #compte_destination_id, #agent_id, date_transaction)
bareme_frais (id, type_transaction, montant_min, montant_max, frais)
plafonds     (id, type_compte, type_transaction, montant_journalier, UNIQUE(type_compte, type_transaction))
journal_actions (id, auteur, action, details, date_action)
```
Cardinalités : un utilisateur a un compte ; un agent est un utilisateur de rôle AGENT ; une transaction relie un compte source à un compte destination et, le cas échéant, à un agent.

**Cas d'utilisation (résumé)** : Client → se connecter, consulter solde, transférer, historique, relevé. Agent → dépôt, retrait, consulter commissions. Administrateur → gérer agents, comptes (bloquer), barème, plafonds, approvisionner, consulter transactions et journal.
_(Insérer ici le diagramme de cas d'utilisation et le diagramme de classes réalisés avec l'outil de votre choix.)_

## 4. Réalisation
**Architecture en couches** : `controller` (web, aucune logique métier) → `service` (règles de gestion) → `repository` (Spring Data JPA) → `entity` ; `dto` pour les formulaires ; `exception` + `@ControllerAdvice` pour les erreurs.
**Technologies** : Java 17, Spring Boot 3.2, Spring Data JPA/Hibernate, MySQL 8, Spring Security 6 (BCrypt, rôles), Thymeleaf, Bootstrap 5, JUnit 5/Mockito, Maven, Git.

**Sécurité.** Connexion par formulaire (identifiant = téléphone), mots de passe BCrypt, URL protégées par rôle (`/admin`, `/agent`, `/client`), CSRF actif, tri limité à une liste blanche de champs.

**Extraits à commenter dans le rapport** :
1. `TransactionService.transferer(...)` : vérification d'idempotence → verrouillage des deux comptes dans l'ordre des identifiants (`SELECT ... FOR UPDATE`, évite les interblocages) → contrôle des blocages → calcul des frais → plafond (R3) → `debiter` (R2) → enregistrement. Le tout dans `@Transactional` : une exception annule tout (R1).
2. `PlafondService.verifier(...)` : cumul du jour via `TransactionRepository.cumulMontant` comparé au plafond du type de compte.
3. `FraisService.enregistrer(...)` : refuse les tranches qui se chevauchent.

**Captures d'écran** : _(à insérer : connexion, tableau de bord client, transfert réussi, refus par plafond, liste des agents, barème, journal)_.

## 5. Tests
**Tests unitaires** (JUnit 5, Mockito, couche service) : 17 tests — `FraisServiceTest` (5), `PlafondServiceTest` (3), `TransactionServiceTest` (9) : transfert nominal, solde insuffisant (R2), plafond dépassé (R3), compte bloqué, idempotence, montant invalide, dépôt, retrait. Lancer `mvn test` et reporter le résultat : _à compléter_.
**Tests fonctionnels** : voir `docs/scenarios-de-test.md` (15 scénarios). Reporter les résultats observés et les captures : _à compléter_.

## 6. Difficultés rencontrées et solutions
- Éviter la perte de mise à jour lors d'opérations simultanées sur un même compte → verrouillage pessimiste, ordre croissant des identifiants.
- Un double clic ne doit pas débiter deux fois → clé d'idempotence unique générée à l'ouverture du formulaire.
- Un agent n'aurait jamais de float de départ → ajout d'un compte système et d'une opération d'approvisionnement.
- Cumul journalier d'un transfert : ne compter que les transferts émis, pas les reçus → requête dédiée.
- _(Ajouter les difficultés réellement rencontrées pendant les tests.)_

## 7. Conclusion et perspectives
L'application couvre les fonctionnalités F1 à F8, les règles R1 à R3 et le socle commun S1 à S8. Perspectives : API REST sécurisée par JWT (E1), notifications SMS/e-mail simulées, annulation de transaction par l'administrateur, tableau de bord graphique, remplacement du CDN Bootstrap par une copie locale.

## 8. Annexes
Scripts SQL : `database/schema.sql`, `database/donnees_demo.sql` · Comptes de test : voir `README.md` · Répartition des tâches : projet individuel · Suivi du travail : `PROGRESS.md`.
