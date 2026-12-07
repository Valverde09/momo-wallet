# Scénarios de test manuels (à jouer après `mvn spring-boot:run`)

Cocher la colonne « Résultat » après exécution et joindre une capture d'écran (livrable L4). Mot de passe de tous les comptes : `Passer123!`.
Barème de démonstration : transfert 0–5 000 → 50 ; 5 001–25 000 → 150 ; 25 001–100 000 → 400 ; retrait 5 001–25 000 → 300 ; dépôt gratuit.

| N° | Rôle | Scénario | Résultat attendu | Résultat |
|---|---|---|---|---|
| 1 | Tous | Connexion avec un mauvais mot de passe | Message d'erreur sur la page de connexion | ☐ |
| 2 | Client | Ouvrir `/admin/comptes` connecté en client | Page « Accès refusé » (403) | ☐ |
| 3 | Client 066000001 | Transférer 5 000 FCFA vers le compte de 066000002 | Solde −5 150 ; bénéficiaire +5 000 ; message avec référence | ☐ |
| 4 | Client | Transférer plus que le solde | Message « Solde insuffisant » ; aucun solde modifié (R2) | ☐ |
| 5 | Client | Transférer 600 000 FCFA (plafond 500 000) | Refus « Plafond journalier dépassé » (R3) | ☐ |
| 6 | Client | Double-cliquer rapidement sur « Envoyer » | Une seule transaction dans l'historique (E2) | ☐ |
| 7 | Agent 077000001 | Retrait de 10 000 sur un compte client | Client −10 300 ; float agent +10 000 + commission 120 | ☐ |
| 8 | Agent | Dépôt de 20 000 sur un compte client | Client +20 000 (dépôt gratuit) ; float −20 000 | ☐ |
| 9 | Admin | Bloquer le compte 066000002 puis lui envoyer de l'argent | Refus « compte bloqué » (F7) ; déblocage rétablit l'opération | ☐ |
| 10 | Admin | Ajouter la tranche transfert 4 000–8 000 | Refus : chevauchement avec une tranche existante | ☐ |
| 11 | Admin | Modifier un plafond puis le supprimer (confirmation) | Plafond mis à jour, puis supprimé après confirmation | ☐ |
| 12 | Admin | Créer un agent, l'approvisionner de 500 000 | Agent visible avec float 500 000 ; ligne « Approvisionnement » | ☐ |
| 13 | Admin | Consulter le journal | Chaque opération ci-dessus apparaît (qui, quoi, quand) | ☐ |
| 14 | Client | Relevé du mois puis « Imprimer » | Entrées, sorties et solde cohérents ; menu masqué à l'impression | ☐ |
| 15 | Admin | Recherche et tri sur comptes et transactions, pagination | Résultats filtrés et triés, pages navigables | ☐ |

## Vérification de cohérence (SQL)
La somme des soldes de tous les comptes doit diminuer exactement du total des frais depuis le démarrage (les frais quittent le circuit) :
`SELECT SUM(solde) FROM comptes;` à comparer à `1000000000` moins `SELECT SUM(frais) FROM transactions;` (les commissions des agents sont créditées aux comptes agents).
