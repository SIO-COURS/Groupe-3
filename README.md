# Sporteo

Application Android (Java) d'e-commerce et de gestion de stocks pour une enseigne de sport.
Projet de groupe BTS SIO option SLAM, Atelier Pro 2026-2027, Groupe 3.

L'application lit directement une base **MySQL** en **JDBC** (pilote MySQL Connector/J 5.1.49), sans API intermédiaire.

## Fonctionnalités (sprint en cours)

- Connexion (email + mot de passe bcrypt, table `UTILISATEUR`) : premier écran, ouvre le catalogue.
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
│   ├── auth/Connexion.java  écran de connexion (premier écran)
│   ├── CatalogueActivity.java, FicheProduitActivity.java
│   └── ProduitAdapter.java, RubriqueAdapter.java, Diagnostic.java
├── app/src/main/res/
│   ├── layout/          écrans et lignes de liste
│   ├── menu/            menu_navigation.xml (barre du bas)
│   └── values/          colors.xml (charte), styles.xml (apparence), themes.xml
├── app/Script bdd/
│   ├── sporteo_mlr1.sql                 base complète (MLR de l'équipe) + jeu de test
│   ├── jeu_test_mission1.sql            comptes complémentaires
│   └── catalogue_enrichi_et_admin.sql   produits en plus + compte admin root/root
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
| `DB_HOTE` | `10.0.2.2` avec Docker, `127.0.0.1` + tunnel adb avec WAMP, IP du PC pour un vrai téléphone en Wi-Fi |
| `DB_PORT` | `3306` |
| `DB_BASE` | `sporteo` |
| `DB_UTILISATEUR` / `DB_MOT_DE_PASSE` | compte applicatif `sporteo_app` |
| `MYSQL_ROOT_PASSWORD`, `PMA_PORT` | utilisés seulement par Docker |

### 2. La base MySQL : WAMP **ou** Docker

#### Option A : WAMP (MySQL 8.4)

1. Dans `my.ini` de WAMP, section `[mysqld]`, ajouter `mysql_native_password=ON`, puis redémarrer MySQL.
2. phpMyAdmin → Importer, **dans cet ordre**, les fichiers de `app/Script bdd/` :
   1. `sporteo_mlr1.sql` (recrée toute la base `sporteo` et le compte `sporteo_app`)
   2. `jeu_test_mission1.sql`
   3. `catalogue_enrichi_et_admin.sql`
3. Si le mot de passe de `sporteo_app` dans `.env` n'est pas celui du script, phpMyAdmin → SQL :
   ```sql
   ALTER USER 'sporteo_app'@'%' IDENTIFIED WITH mysql_native_password BY 'MOT_DE_PASSE';
   ```

#### Option B : Docker Desktop

Prérequis : [Docker Desktop pour Windows](https://www.docker.com/products/docker-desktop/) (moteur WSL 2). Il contient la commande `docker` et `docker compose`.
Installation (PowerShell), puis redémarrer le PC et lancer Docker Desktop une première fois :

```powershell
winget install -e --id Docker.DockerDesktop
```

Arrêter le MySQL de WAMP s'il tourne sur le même port.

```powershell
docker compose up -d        # crée MySQL + phpMyAdmin et importe les 3 scripts au premier lancement
docker compose ps           # vérifier que sporteo-mysql est "healthy"
docker compose down         # arrêter
docker compose down -v      # tout effacer pour réimporter le SQL
```

phpMyAdmin : http://localhost:8081 (port `PMA_PORT`).
Le compte `sporteo_app` est créé automatiquement en `mysql_native_password` avec les valeurs du `.env`.

> L'émulateur Android ne tourne pas dans Docker : il reste lancé par Android Studio. Docker ne sert qu'à la base.

### 3. Relier l'émulateur à la base

Dans l'émulateur, le PC s'appelle `10.0.2.2` (`127.0.0.1` désigne le téléphone lui-même).

| Base | `DB_HOTE` dans `.env` | Tunnel adb |
|---|---|---|
| **Docker** | `10.0.2.2` | inutile |
| **WAMP** | `127.0.0.1` | obligatoire (le pare-feu Windows bloque `10.0.2.2:3306` vers le MySQL de WAMP) |

Tunnel pour WAMP (émulateur allumé, à refaire après chaque redémarrage de l'émulateur ou du PC) :

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:3306 tcp:3306
```

Après un changement de `DB_HOTE` : Sync Gradle puis Run.
Erreur `failed to connect to /127.0.0.1 (port 3306)` = tunnel manquant. `Communications link failure` = base arrêtée ou mauvais `DB_HOTE`.
Vrai téléphone en Wi-Fi : mettre l'IP du PC dans `DB_HOTE`.

### 4. Lancer

1. Démarrer Docker Desktop (les conteneurs repartent seuls) ou WAMP (icône verte), jamais les deux : ils veulent le même port 3306.
2. Allumer l'émulateur (+ `adb reverse` seulement avec WAMP).
3. Android Studio : Run (configuration `app`).
4. Se connecter (voir les comptes ci-dessous) : le catalogue s'ouvre.

### Comptes de test

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `root` | `root` | DIRECTION (compte admin, développement uniquement) |
| `claire.martin@sporteo.test` | `password` | DIRECTION |
| `paul.durand@sporteo.test` | `password` | RESPONSABLE |
| `sophie.bernard@sporteo.test` | `password` | VENDEUR |
| `emma.leroy@example.com` | `password` | CLIENT |

## Tests de validation (démo de review)

| Action | Résultat attendu |
|---|---|
| Univers Running | 3 produits : Chaussures Road Pro, Chaussures Run Light, T-shirt Respirant |
| Recherche « chaussures » | 3 produits |
| « Coupe-vent Running 2024 » | n'apparaît nulle part (produit inactif) |
| Chaussures Road Pro, 42, Noir | « Sporteo Lyon Part-Dieu : 4 en stock · Sporteo Paris Centre : 8 en stock » |
| Chaussures Run Light, 42, Bleu | « … Lyon Part-Dieu : rupture · … Paris Centre : rupture », bouton panier grisé |
| Modifier `STOCK` dans phpMyAdmin puis rouvrir la fiche | la nouvelle valeur s'affiche |

Ces cas viennent du jeu de test de `sporteo_mlr1.sql` (produits 1 à 10) : ne pas les modifier.

## Travail en groupe (Git)

- Ne jamais committer `.env` (il est dans `.gitignore`), seulement `.env.example`.
- Une branche par fonctionnalité (`feature/...`), puis Pull Request vers `master`.
- Avant de commencer : `git pull`.
