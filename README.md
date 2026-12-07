# MoMo Gabon — Portefeuille électronique (thème 12)

Simulation de mobile money : dépôts et retraits chez des agents, transferts entre clients, frais par tranche,
plafonds journaliers, commissions des agents, blocage de comptes. Projet INPTIC, Licence 2 Génie Informatique,
module « Framework Java » (Spring Boot 3, Java 17, Maven, MySQL 8, Thymeleaf, Spring Security).

## Prérequis
- JDK 17 ou plus, Maven 3.9+, MySQL 8 démarré en local
- Accès Internet pour le navigateur (Bootstrap est chargé depuis un CDN) et pour Maven au premier build

## Installation et lancement
1. (Facultatif) créer la base : `mysql -u root -p < database/schema.sql` — l'application la crée aussi toute seule.
2. Définir les identifiants MySQL dans l'environnement (rien n'est écrit dans le dépôt) :
   - Linux / macOS : `export DB_USERNAME=root DB_PASSWORD=votre_mot_de_passe`
   - Windows (PowerShell) : `$env:DB_USERNAME="root"; $env:DB_PASSWORD="votre_mot_de_passe"`
3. Lancer : `mvn spring-boot:run` puis ouvrir http://localhost:8080
4. Tests : `mvn test`

Au premier démarrage (base vide), l'application crée le barème, les plafonds et les comptes de test ci-dessous.
Désactivation : `MOMO_DEMO_DATA=false`. Le mot de passe de démonstration se change avec `MOMO_DEMO_PASSWORD`.

## Avec XAMPP (MariaDB)
1. Dans le panneau XAMPP, démarrer **MySQL** (c'est MariaDB). Par défaut : utilisateur `root`, mot de passe vide, port 3306.
2. Activer le profil : variable d'environnement `SPRING_PROFILES_ACTIVE=xampp` (Eclipse : Run Configurations > Environment).
   Ne pas définir `DB_PASSWORD` si `root` n'a pas de mot de passe.
3. (Facultatif) phpMyAdmin > Importer > `database/schema.sql`. Sinon l'application crée la base toute seule.

## Comptes de test (mot de passe : `Passer123!`)
| Rôle | Téléphone (identifiant) | Remarque |
|---|---|---|
| ADMIN | 060000001 | compte système (trésorerie), barème, plafonds, agents, comptes |
| AGENT | 077000001 | code AG0001, float de départ 2 000 000 FCFA, commission 40 % des frais |
| CLIENT | 066000001 | Marie Obame, 150 000 FCFA |
| CLIENT | 066000002 | Jean Nzamba, 40 000 FCFA |

Les numéros de compte (GA + 10 chiffres) sont affichés dans « Mon compte » et dans la liste admin des comptes.

## Fonctionnalités
- F1 comptes client (auto-inscription) et agent (admin) · F2 dépôt/retrait via agent · F3 transfert client à client
- F4 historique filtrable, paginé, relevé imprimable · F5 barème de frais par tranche · F6 plafonds journaliers
- F7 blocage/déblocage · F8 commissions des agents · approvisionnement du float par l'admin
- R1 transactions atomiques `@Transactional` + verrouillage pessimiste · R2 solde jamais négatif · R3 plafond journalier
- E2 protection contre le double envoi (clé d'idempotence par formulaire). E1 (API REST + JWT) non réalisée.
- Socle S1 à S8 : rôles, CRUD (agents, barème, plafonds), recherche/tri/pagination, validation en français,
  `@ControllerAdvice` + pages d'erreur, transactions, tableaux de bord par rôle, journal des actions.

## Règles de calcul
- Transfert : expéditeur débité de `montant + frais`, bénéficiaire crédité de `montant`.
- Dépôt : float agent débité de `montant`, client crédité de `montant − frais`, agent crédité de sa commission.
- Retrait : client débité de `montant + frais`, float agent crédité de `montant + commission`.
- Commission = frais × taux de l'agent / 100. Les comptes ne se suppriment pas : ils se bloquent.

## Structure
`config` (sécurité, jeu de démo) · `entity` · `repository` · `service` (logique métier) · `controller` · `dto` · `exception` · `util`
· `resources/templates` (Thymeleaf) · `database/` (scripts SQL) · `docs/` (rapport, scénarios de test) · `PROGRESS.md` (suivi du travail)
