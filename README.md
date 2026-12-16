<p align="center"><img src="docs/images/logo_sporteo.png" alt="Sporteo" width="320"></p>

<p align="center">Application Android de vente et de gestion des stocks d'une enseigne de sport.<br>
Une seule base, deux espaces : le client et le vendeur voient le même stock en temps réel.</p>

<p align="center"><img src="docs/images/captures_client.jpg" alt="Écrans de l'espace client" width="700"></p>

## Fonctionnalités

- **Client** : catalogue de 354 produits, recherche et filtres, stock par magasin, panier, commande, suivi, avis, envies.
- **Vendeur** : stock et alertes, réassort, vente en caisse, commandes et clients de son magasin.
- **Direction** : gestion du catalogue et tableau de bord (chiffre d'affaires, marge, ruptures, meilleures ventes).

## Technologies

Java 11 · Android (API 24 à 37) · Material 3 · MySQL 8.4 · JDBC · Docker · JUnit

## Installation

Prérequis : Docker Desktop, Android Studio 2026.2 ou plus récent, port 3306 libre.

1. Cloner le dépôt, puis créer un fichier `.env` à la racine :

   ```properties
   DB_HOTE=10.0.2.2
   DB_PORT=3306
   DB_BASE=sporteo
   DB_UTILISATEUR=a_demander_au_groupe
   DB_MOT_DE_PASSE=a_demander_au_groupe
   MYSQL_ROOT_PASSWORD=a_choisir
   PMA_PORT=8081
   ```

2. Placer `codes_vendeur.local.sql` (à demander au groupe) dans `app/Script bdd/`.
3. Lancer la base, importée toute seule en une minute environ :

   ```powershell
   docker compose up -d
   ```

4. Ouvrir le projet dans Android Studio, attendre le Sync, puis **Run** sur un émulateur.

Remettre la base à zéro : `docker compose down -v`, puis `docker compose up -d`.

## Tests

```powershell
.\gradlew.bat testDebugUnitTest
```

106 tests. Ceux qui utilisent la base sont ignorés si elle n'est pas lancée.

## Structure

```
app/src/main/java/fr/sio/sporteo/
├── auth/ client/ vendeur/ direction/ commande/   écrans
├── data/                                         requêtes SQL
├── metier/ model/                                règles et objets métier
└── ui/                                           composants d'affichage
app/Script bdd/                                   scripts de la base
outils/                                           génération des données
```

## Liens

[Documentation complète](docs/DOCUMENTATION.md) · [Trello](https://trello.com/b/EHfWGns2/sporteo-ap)

BTS SIO SLAM · Atelier Pro 2026-2027 · Groupe 3
