# Sporteo

Application Android (Java) d'e-commerce et de gestion de stocks pour une enseigne de sport.
Projet de groupe BTS SIO option SLAM, Atelier Pro 2026-2027, Groupe 3.

L'application lit directement une base **MySQL** en **JDBC** (pilote MySQL Connector/J 5.1.49), sans API intermédiaire.

## Fonctionnalités (sprint en cours)

- Catalogue : univers → catégories → produits, lus en base.
- Menu dynamique : une pastille par univers (chargée depuis la table `UNIVERS`) pour sauter d'un univers à l'autre.
- Barre de navigation en bas de l'écran : Catalogue, Recherche, Favoris, Compte. Favoris et Compte arriveront aux prochains sprints.
- Recherche sur le nom du produit (`WHERE NOM_PRODUIT LIKE ?`).
- Filtres : marque, prix maximum, disponible uniquement.
- Fiche produit : taille puis couleur (seulement les combinaisons qui existent), stock par magasin relu en base, bouton « Ajouter au panier » grisé en cas de rupture.

## Arborescence

```
Sporteo/
├── app/src/main/java/fr/sio/sporteo/
│   ├── data/            BaseDeDonnees (connexion), CatalogueDao (requêtes SQL), Requete (thread réseau)
│   ├── model/           Produit, Rubrique, Variante, DispoMagasin, FiltreProduit
│   ├── CatalogueActivity.java, FicheProduitActivity.java
│   └── ProduitAdapter.java, RubriqueAdapter.java, Diagnostic.java
├── app/src/main/res/
│   ├── layout/          écrans et lignes de liste
│   ├── menu/            menu_navigation.xml (barre du bas)
│   └── values/          colors.xml (charte), styles.xml (apparence), themes.xml
├── sql/sporteo_catalogue.sql   structure + données du catalogue
├── docker-compose.yml          MySQL 8.4 + phpMyAdmin (alternative à WAMP)
├── .env.example                modèle des identifiants (à copier en .env)
└── README.md
```

## Installation

### 1. Identifiants : le fichier `.env`

Les identifiants de la base ne sont **jamais** écrits dans le code ni envoyés sur Git.

1. Copier `.env.example` en `.env` (même dossier).
2. Mettre le vrai mot de passe dans `DB_MOT_DE_PASSE` (demander au groupe).
3. Android Studio : **Sync Project with Gradle Files**, puis Run.

Gradle lit `.env` et place les valeurs dans `BuildConfig`, que `BaseDeDonnees.java` utilise.

| Clé | Rôle |
|---|---|
| `DB_HOTE` | `127.0.0.1` avec l'émulateur + tunnel adb, IP du PC pour un vrai téléphone en Wi-Fi |
| `DB_PORT` | `3306` |
| `DB_BASE` | `sporteo` |
| `DB_UTILISATEUR` / `DB_MOT_DE_PASSE` | compte applicatif `sporteo_app` |
| `MYSQL_ROOT_PASSWORD`, `PMA_PORT` | utilisés seulement par Docker |

### 2. La base MySQL : WAMP **ou** Docker

#### Option A : WAMP (MySQL 8.4)

1. Dans `my.ini` de WAMP, section `[mysqld]`, ajouter `mysql_native_password=ON`, puis redémarrer MySQL.
2. phpMyAdmin → Importer `sql/sporteo_catalogue.sql`.
3. phpMyAdmin → SQL, une seule fois (remplacer `MOT_DE_PASSE` par la valeur du `.env`) :
   ```sql
   CREATE USER IF NOT EXISTS 'sporteo_app'@'%' IDENTIFIED WITH mysql_native_password BY 'MOT_DE_PASSE';
   ALTER USER 'sporteo_app'@'%' IDENTIFIED WITH mysql_native_password BY 'MOT_DE_PASSE';
   GRANT SELECT ON sporteo.* TO 'sporteo_app'@'%';
   FLUSH PRIVILEGES;
   ```

#### Option B : Docker Desktop

Prérequis : [Docker Desktop pour Windows](https://www.docker.com/products/docker-desktop/) (moteur WSL 2). Il contient la commande `docker` et `docker compose`.
Arrêter le MySQL de WAMP s'il tourne sur le même port.

```powershell
docker compose up -d        # crée MySQL + phpMyAdmin et importe le SQL au premier lancement
docker compose ps           # vérifier que sporteo-mysql est "healthy"
docker compose down         # arrêter
docker compose down -v      # tout effacer pour réimporter le SQL
```

phpMyAdmin : http://localhost:8081 (port `PMA_PORT`).
Le compte `sporteo_app` est créé automatiquement en `mysql_native_password` avec les valeurs du `.env`.

> L'émulateur Android ne tourne pas dans Docker : il reste lancé par Android Studio. Docker ne sert qu'à la base.

### 3. Relier l'émulateur à la base (tunnel adb)

Le pare-feu Windows bloque `10.0.2.2:3306` depuis l'émulateur. On passe donc par adb (émulateur allumé) :

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:3306 tcp:3306
```

À refaire après chaque redémarrage de l'émulateur ou du PC. Erreur `failed to connect to /127.0.0.1 (port 3306)` = tunnel manquant.
Vrai téléphone : soit en USB avec la même commande, soit en Wi-Fi en mettant l'IP du PC dans `DB_HOTE`.

### 4. Lancer

1. Démarrer WAMP (icône verte) ou `docker compose up -d`.
2. Allumer l'émulateur, faire le `adb reverse`.
3. Android Studio : Run (configuration `app`).

## Tests de validation (démo de review)

| Action | Résultat attendu |
|---|---|
| Univers Running | 3 produits : Chaussures Road Pro, Chaussures Run Light, Short Running Flex |
| Recherche « chaussures » | 3 produits |
| « Coupe-vent Running 2024 » | n'apparaît nulle part (produit inactif) |
| Chaussures Road Pro, 42, Noir | « Lyon : 4 en stock · Paris : 8 en stock » |
| Chaussures Run Light, 42, Bleu | « Lyon : rupture · Paris : rupture », bouton panier grisé |
| Modifier `STOCK` dans phpMyAdmin puis rouvrir la fiche | la nouvelle valeur s'affiche |

Les lignes `[DEMO]` du script SQL portent ces cas : ne pas les modifier.

## Travail en groupe (Git)

- Ne jamais committer `.env` (il est dans `.gitignore`), seulement `.env.example`.
- Une branche par fonctionnalité (`feature/...`), puis Pull Request vers `master`.
- Avant de commencer : `git pull`.
