# PROGRESS.md — Thème 12 : Portefeuille électronique (mobile money)

Projet INPTIC L2 Génie Informatique, module Framework Java. Projet individuel.
Dossier du projet : `momo-wallet/` (Spring Boot 3.2.5, Java 17, Maven, MySQL 8, Thymeleaf + Bootstrap).
Mise à jour : à la fin de chaque étape.

## Point de reprise (à lire en premier)

**Toutes les étapes de développement sont terminées. Reste à faire par l'utilisateur (voir étape 6).**
Reprendre à : (1) `mvn clean test` puis `mvn spring-boot:run` chez l'utilisateur et corriger toute erreur de compilation rapportée ;
(2) jouer `docs/scenarios-de-test.md` et prendre les captures ; (3) compléter `docs/rapport.md` (nom, diagrammes UML, captures, résultats de tests).

## Conventions de conception (décisions prises, à respecter)

- Identifiant de connexion = téléphone. Un utilisateur a exactement un compte (CLIENT ou AGENT).
- Montants en `BigDecimal` (15,2), devise FCFA.
- Dépôt (via agent) : float de l'agent débité de `montant` ; client crédité de `montant - frais` ;
  agent crédité de sa commission (= frais × taux agent / 100).
- Retrait (via agent) : client débité de `montant + frais` ; agent crédité de `montant + commission`.
- Transfert : expéditeur débité de `montant + frais` ; bénéficiaire crédité de `montant`.
- Frais = tranche du barème (frais fixes) selon type et montant. Aucune tranche : opération refusée.
- Plafond journalier cumulé par (type de compte, type de transaction) ; cumul du jour via `TransactionRepository.cumulMontant`.
- R1 : toutes les opérations dans `@Transactional` ; comptes verrouillés (`CompteRepository.verrouiller`, ordre croissant des id).
- R2 : `SoldeInsuffisantException` si solde < montant à débiter. R3 : `PlafondDepasseException`.
- E2 (idempotence) : clé unique par formulaire ; si la clé existe déjà, on renvoie la transaction existante.
- Les comptes ne se suppriment pas (traçabilité financière) : ils se bloquent / débloquent.
- Ajouts décidés à l'étape 2 : `TypeCompte.SYSTEME` (compte de trésorerie de l'admin) et `TypeTransaction.APPROVISIONNEMENT`
  (l'admin crédite le float d'un agent depuis le compte système). Sans cela un agent n'aurait jamais de float.
- `OperationDto` sert pour dépôt, retrait, transfert et approvisionnement (champs : numeroCompte, montant, cle UUID).
- Les formulaires barème et plafond utilisent directement les entités `BaremeFrais` et `Plafond` (annotations de validation dessus).
- `Transaction.impactSur(compteId)` donne la variation signée du solde, pour l'affichage de l'historique.
- Comptes de démonstration créés par `DataInitializer` au premier démarrage (hash BCrypt calculé par Spring).

## État par étape

| Étape | Contenu | État |
|---|---|---|
| 0 | Analyse du cahier des charges, choix de conception | Terminée |
| 1 | Socle : pom, configuration, entités, repositories, exceptions | Terminée |
| 2 | Services métier (frais, plafonds, transactions, comptes, audit, tableau de bord) | Terminée |
| 3 | Sécurité (Spring Security, rôles) et contrôleurs, `@ControllerAdvice` | Terminée |
| 4 | Vues Thymeleaf (login, client, agent, admin, erreurs) | Terminée |
| 5 | Jeu de démo, scripts SQL, tests unitaires, README | Terminée |
| 6 | Rapport, scénarios de test, finitions | Terminée (trames) ; compilation, captures et résultats à compléter par l'utilisateur |

## Ajout post-livraison — déploiement Render (gratuit)

`Dockerfile` (build Maven multi-étapes, JAVA_OPTS limité), `.dockerignore`, `application-prod.properties` (PostgreSQL, variables d'environnement),
dépendance `postgresql` dans `pom.xml`, guide `docs/deploiement-render.md`. Raison de PostgreSQL : pas de MySQL gratuit chez Render ni chez Aiven (offre retirée).
**Non testé** (ni compilation ni exécution sous PostgreSQL). Point de vigilance si erreur : requêtes JPQL avec paramètres nuls (`:type is null`) sous PostgreSQL.
Reprendre à : l'utilisateur suit `docs/deploiement-render.md` et rapporte les logs en cas d'échec.

## Ajout post-livraison — compatibilité XAMPP / MariaDB

L'utilisateur utilise XAMPP (MariaDB). Ajouts : dépendance `mariadb-java-client` dans `pom.xml`, `application-xampp.properties`
(profil `xampp`, URL `jdbc:mariadb://`, `MariaDBDialect`), section XAMPP du README. Reste à valider chez l'utilisateur.

## Étape 6 — Documentation (terminée)

**Fichiers créés** : `docs/scenarios-de-test.md` (15 scénarios manuels, colonne Résultat vide), `docs/rapport.md` (plan de l'annexe B rédigé ; à compléter : nom, diagrammes UML, captures, résultats).
**Interface** : Thymeleaf (pas d'API REST), donc captures d'écran plutôt que collection Postman pour le livrable L4. E1 (JWT) non réalisée.
**Restant (utilisateur)** : compiler/tester, captures, compléter le rapport, initialiser Git (`git init`, commits réguliers).
**Erreurs** : aucune nouvelle.

## Étape 5 — Démo, SQL, tests, README (terminée)

**Fonctionnalités terminées** : jeu de démonstration (admin, 1 agent, 2 clients, barème, plafonds, soldes de départ obtenus par de vraies opérations),
scripts SQL, 17 tests unitaires, README.

**Fichiers créés ou modifiés**
- `MomoWalletApplication.java` (**oubli découvert à la vérification de reprise** : la classe principale n'existait pas)
- `config/DataInitializer.java`, `database/schema.sql`, `database/donnees_demo.sql`, `README.md`
- `src/test/.../service/` : `FraisServiceTest` (5), `PlafondServiceTest` (3), `TransactionServiceTest` (9) — JUnit 5 + Mockito
- `application.properties` : suppression de `spring.messages.basename` (fichier inexistant)

**En cours** : rien. **Restant** : étape 6.

**Erreurs rencontrées et résolution**
- Classe `@SpringBootApplication` manquante : créée.
- Mots de passe BCrypt impossibles à pré-calculer ici (pas de bibliothèque) : les comptes de test sont créés par `DataInitializer`, donc `donnees_demo.sql` ne contient que barème et plafonds.
- Toujours non compilé ni exécuté (pas de Maven ni de réseau) : les tests n'ont **pas** été lancés. Contrôles faits : imports internes cohérents, vues référencées présentes.

## Étape 3 — Sécurité et contrôleurs (terminée)

**Fonctionnalités terminées** : S1 (formulaire de connexion par téléphone, BCrypt, rôles CLIENT/AGENT/ADMIN, URL protégées par rôle),
S5 (`@ControllerAdvice`), S3 (recherche/tri/pagination côté contrôleurs : comptes, transactions, historique client et agent),
routes F1 à F8 exposées.

**Fichiers créés**
- `security/CompteUserDetailsService`, `config/SecurityConfig`
- `controller/` : `GlobalExceptionHandler`, `ModelAdvice` (attribut `nomUtilisateur`), `HomeController`, `AuthController`, `ClientController`, `AgentController`, `AdminController`
- `util/Pagination`, `dto/AgentVue`
- Modifié : `service/UtilisateurService` (+ `trouverAgentParTelephone`)

**Vues attendues par les contrôleurs (à créer à l'étape 4)** — attributs de modèle entre parenthèses :
- `login` (param `erreur`, `deconnecte` ; champs `telephone`, `motDePasse` ; flash `succes`), `inscription` (objet `inscription`, `erreur`)
- `client/dashboard` (`stats`, `derniers`, `compteId`), `client/transfert` (`operation`, `stats`, `erreur`),
  `client/historique` (`page`, `compteId`, `types`, `type`, `debut`, `fin`, `tri`, `ordre`), `client/releve` (`compte`, `lignes`, `debut`, `fin`, `entrees`, `sorties`)
- `agent/dashboard` (`stats`, `derniers`), `agent/operation` (`operation`, `mode` = depot|retrait, `titre`, `erreur`; POST vers `/agent/depot` ou `/agent/retrait`),
  `agent/historique` (`page`, `tri`, `ordre`)
- `admin/dashboard` (`stats`, `derniers`), `admin/comptes` (`page`, `q`, `type`, `types`, `tri`, `ordre` ; POST `/admin/comptes/{id}/blocage` param `bloque`),
  `admin/agents` (`page` de `AgentVue`, `q`), `admin/agent-form` (`agent`, `modification`, `erreur`),
  `admin/approvisionnement` (`operation`, `systeme`, `erreur`), `admin/baremes` (`bareme`, `tranches`, `types`, `erreur`),
  `admin/plafonds` (`plafond`, `plafonds`, `typesCompte`, `types`, `erreur`), `admin/transactions` (`page`, `q`, `type`, `types`, `tri`, `ordre`), `admin/journal` (`page`)
- `error/404`, `error/403`, `error/500`, `error/erreur` (attribut `message`)
- Tous les formulaires POST : jeton CSRF (Thymeleaf `th:action`), messages flash `succes`, attribut `erreur`.

**En cours** : rien. **Restant** : étapes 4 à 6.
**Erreurs rencontrées** : aucune nouvelle. Point d'attention : `Transaction.impactSur(...)` est appelée depuis les vues avec `${t.impactSur(compteId)}`.

## Étape 2 — Services métier (terminée)

**Fonctionnalités terminées (couche service)** : F1 (création comptes client/agent), F2/F3 (dépôt, retrait via agent), transfert,
F5 (barème de frais par tranche, anti-chevauchement), F6 (plafonds journaliers), F7 (blocage/déblocage), F8 (commissions),
F4 (historique paginé filtré + relevé), S7 (statistiques), S8 (audit), R1/R2/R3, E2 (idempotence).

**Fichiers créés ou modifiés**
- `service/` : `FraisService`, `PlafondService`, `AuditService`, `CompteService`, `UtilisateurService`, `TransactionService`, `DashboardService`
- `dto/` : `InscriptionDto`, `AgentDto`, `OperationDto`, `StatsAdmin`, `StatsAgent`, `StatsClient`
- `util/Montants.java`
- Modifiés : `entity/TypeCompte`, `entity/TypeTransaction`, `entity/Transaction` (méthode `impactSur`, colonnes type en 20 car.), `entity/BaremeFrais` et `entity/Plafond` (validation)

**En cours** : rien. **Restant** : étapes 3 à 6.

**Erreurs rencontrées et résolution** : aucune nouvelle (projet toujours non compilé, voir étape 1).
Point d'attention : relire à la compilation l'usage de `@Lock` + `order by` dans `CompteRepository.verrouiller`.

## Étape 1 — Socle (terminée)

**Fonctionnalités terminées** : modèle de données complet (Utilisateur, Compte, Agent, Transaction, BaremeFrais, Plafond, JournalAction), accès aux données.

**Fichiers créés**
- `pom.xml`, `.gitignore`, `src/main/resources/application.properties` (identifiants BDD via variables d'environnement)
- `entity/` : `Role`, `TypeCompte`, `TypeTransaction`, `Utilisateur`, `Compte`, `Agent`, `Transaction`, `BaremeFrais`, `Plafond`, `JournalAction`
- `repository/` : `UtilisateurRepository`, `CompteRepository`, `AgentRepository`, `TransactionRepository`, `BaremeFraisRepository`, `PlafondRepository`, `JournalActionRepository`
- `exception/` : `BusinessException`, `SoldeInsuffisantException`, `PlafondDepasseException`, `CompteBloqueException`, `RessourceIntrouvableException`

**En cours** : rien.
**Restant** : voir étapes 2 à 6.

**Erreurs rencontrées et résolution**
1. `mkdir -p {a,b}` n'a pas été développé par `/bin/sh` : dossiers nommés littéralement `{config,...}`. Supprimés puis recréés avec `bash`. Règle : lancer les commandes avec `bash -c` ou éviter les accolades.
2. Environnement sans Maven ni accès réseau : le projet ne peut pas être compilé ni testé ici (Java 21 présent seulement). Le code est donc relu avec soin mais **non compilé** ; à compiler chez l'utilisateur avec `mvn clean test` puis `mvn spring-boot:run`. Toute erreur de compilation rapportée sera corrigée.
