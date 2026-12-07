# Déploiement gratuit sur Render (application + PostgreSQL)

Pourquoi PostgreSQL et pas MySQL : l'offre MySQL gratuite d'Aiven est retirée, et Render ne propose pas MySQL gratuit.
Le projet fonctionne donc en ligne avec PostgreSQL (profil `prod`). En local, XAMPP/MySQL continue de marcher comme avant.
**Ce mode n'a pas pu être testé ici** : en cas d'erreur au démarrage, envoie le texte des logs Render.

## 1. Mettre le code sur GitHub
1. Crée un compte sur github.com, puis un dépôt `momo-wallet` (vide, sans README).
2. Dans le dossier du projet, dans un terminal :
   ```
   git init
   git add .
   git commit -m "Version initiale du portefeuille electronique"
   git branch -M main
   git remote add origin https://github.com/TON_PSEUDO/momo-wallet.git
   git push -u origin main
   ```
   Aucun mot de passe n'est dans le code (tout passe par des variables d'environnement).

## 2. Créer la base PostgreSQL (au choix)
- **Render** : Dashboard > **New +** > **PostgreSQL** > plan **Free**, même région que ton service web. Vérifie sur la page du plan combien de temps la base gratuite reste active.
- **Aiven** : crée un service **PostgreSQL gratuit** (sans carte bancaire). Il s'éteint après inactivité, tu peux le rallumer.

Note : l'hôte, le port (5432), le nom de la base, l'utilisateur et le mot de passe.

## 3. Créer le service web sur Render
1. **New +** > **Web Service** > connecte ton dépôt GitHub.
2. **Runtime / Language : Docker**. Laisse vides *Build Command* et *Start Command*. **Instance Type : Free**.
3. Ajoute ces **variables d'environnement** :

| Clé | Valeur |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | `jdbc:postgresql://HOTE:5432/NOM_BASE` (ajoute `?sslmode=require` pour Aiven ou pour l'adresse externe de Render) |
| `DB_USERNAME` | l'utilisateur de la base |
| `DB_PASSWORD` | le mot de passe de la base |
| `MOMO_DEMO_DATA` | `true` (crée les comptes de test au 1er démarrage) |
| `MOMO_DEMO_PASSWORD` | un mot de passe **fort de ton choix** (pas `Passer123!`) |
| `JAVA_OPTS` | `-Xmx300m -Xss512k -XX:+UseSerialGC` |

**Piège fréquent :** Render donne une adresse du type `postgresql://utilisateur:mdp@hote/base`. Elle ne marche pas telle quelle. Il faut la réécrire en `jdbc:postgresql://hote:5432/base`, avec l'utilisateur et le mot de passe dans `DB_USERNAME` et `DB_PASSWORD`.
Si la base et le service web sont dans la même région Render, utilise l'adresse **interne** de la base (plus simple).

4. Clique sur **Create Web Service**. La première construction prend plusieurs minutes (suis les **Logs**). Quand tu vois « Started MomoWalletApplication », c'est prêt.

## 4. Vérifier
Ouvre l'adresse `https://ton-service.onrender.com` et connecte-toi avec `066000001` et ton `MOMO_DEMO_PASSWORD`. Rejoue ensuite `docs/scenarios-de-test.md`.

## 5. À savoir
- Le service gratuit **s'endort après environ 15 minutes** sans visite, et le réveil peut dépasser 30 secondes. Ouvre le site 2 minutes avant ta soutenance.
- Pour changer le code : `git add . && git commit -m "..." && git push` ; Render redéploie tout seul.
- Ne mets aucune vraie donnée : le site est public.

## 6. Problèmes fréquents
| Symptôme dans les logs | Cause probable |
|---|---|
| `Connection refused` / `UnknownHost` | `DB_URL` mal écrite, ou base éteinte (Aiven) |
| `password authentication failed` | `DB_USERNAME` ou `DB_PASSWORD` faux |
| `SSL` / `no pg_hba.conf entry` | ajoute `?sslmode=require` à `DB_URL` |
| `OutOfMemoryError` ou service tué | baisse `-Xmx` à `256m`, ou le plan gratuit est trop juste |
| « No open ports detected » | ne définis pas `PORT` toi-même : l'application lit celui de Render |
