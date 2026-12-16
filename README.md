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

## Marche à suivre

Il faut Docker Desktop, Android Studio 2026.2 ou plus récent, et le port 3306 libre (WAMP arrêté).

1. Cloner le projet :

   ```powershell
   git clone https://github.com/SIO-COURS/Groupe-3.git
   cd Groupe-3
   ```

2. Ajouter les deux fichiers privés fournis par le groupe, avec les identifiants de connexion :

   | Fichier | Où le mettre |
   |---|---|
   | `.env` | à la racine du projet |
   | `codes_vendeur.local.sql` | dans `app/Script bdd/` |

3. Lancer la base, puis attendre une minute qu'elle se remplisse :

   ```powershell
   docker compose up -d
   ```

4. Ouvrir le dossier dans Android Studio, attendre la fin du Sync, puis **Run** sur un émulateur.

5. Se connecter : **« Se connecter »** pour un client, **« Se connecter en tant que vendeur »** pour un vendeur ou la
   direction. On peut aussi visiter sans compte.

En cas de problème, repartir d'une base neuve : `docker compose down -v`, puis `docker compose up -d`.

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
