<p align="center">
  <img src="docs/images/logo_sporteo.png" alt="Sporteo" width="360">
</p>

<p align="center"><b>L'énergie du sport, à portée de main.</b><br>
Application mobile Android de vente et de gestion des stocks de l'enseigne Sporteo<br>
BTS SIO option SLAM · Atelier Pro · 2026-2027 · Groupe 3</p>

---

## Sommaire

1. [Le projet en bref](#1-le-projet-en-bref)
2. [Ce que fait l'application](#2-ce-que-fait-lapplication)
3. [Exigences du cahier des charges](#3-exigences-du-cahier-des-charges)
4. [Charte graphique](#4-charte-graphique)
5. [Architecture](#5-architecture)
6. [Base de données](#6-base-de-données)
7. [Installation](#7-installation)
8. [Tests](#8-tests)
9. [Organisation de l'équipe](#9-organisation-de-léquipe)
10. [Limites connues et suites possibles](#10-limites-connues-et-suites-possibles)

---

## 1. Le projet en bref

Sporteo est une enseigne d'articles de sport qui a grandi plus vite que ses outils : chaque magasin
suit son stock dans son coin, les clients ne savent pas si leur taille est disponible avant de se
déplacer, les vendeurs quittent le client pour aller vérifier sur un poste fixe, et la direction
pilote « au feeling ».

L'application répond avec **une seule base de données et deux espaces connectés** :

| Espace | Pour qui | En une phrase |
|---|---|---|
| **Client** | visiteurs et clients inscrits | une vitrine vivante : parcourir, trouver sa taille, voir la disponibilité réelle, acheter en confiance, suivre sa commande |
| **Vendeur** | vendeurs, responsables, direction | un « couteau suisse » en magasin : stock en temps réel, réassort, ventes, commandes, fiche client, catalogue, tableaux de bord |

La règle d'or du client Sporteo : **ce que voit le client et ce que voit le vendeur racontent toujours
la même histoire**. Si un client achète le dernier article, le vendeur le voit tout de suite ; si un vendeur
ajoute du stock, le client le voit à la prochaine ouverture de la fiche. Plus jamais de survente.

Le dossier `Contexte/` contient les documents du client : contexte, consignes, cahier des
charges, charte graphique, logo, maquettes des indicateurs.

---

## 2. Ce que fait l'application

### Parcours client

1. **Connexion** ou **« Continuer sans compte »** (un visiteur peut tout parcourir).
2. **Catalogue** : bannière, cartes des 7 univers, produits les mieux notés, puis les catégories et les produits.
3. **Recherche** par nom et **filtres** (bouton à droite de la recherche) : marque, prix maximum, taille, couleur,
   « disponible uniquement ».
4. **Fiche produit** : prix, description, choix taille puis couleur (seules les combinaisons qui existent),
   **disponibilité par magasin relue en base**, avis clients, bouton ♡ « envie ».
5. **Panier** : quantités modifiables, choix du magasin de retrait, disponibilité de chaque article dans ce magasin.
   **Un article en rupture de stock ne peut pas y entrer** (voir ci-dessous).
6. **Paiement simulé** par carte, puis **suivi** : Payée → Préparée → Remise au client.
7. **Mon compte** : mes commandes, mes envies, mon profil, changer de mot de passe, **supprimer mon compte** (RGPD).

#### Rupture de stock : ce que voit le client

| Où | Ce qui s'affiche |
|---|---|
| Catalogue, envies | carte grisée avec la pastille **« Rupture de stock »** ; « Plus que 3 » quand il en reste peu |
| Fiche produit | tailles et couleurs épuisées **barrées**, encadré orange, bouton **« Rupture de stock » bloqué** |
| Panier | le bouton **+** s'arrête au stock disponible ; un article épuisé depuis est signalé et **bloque le paiement** |

La règle est aussi contrôlée **en base** (`PanierDao.ajouter`) : même si le stock tombe à 0 pendant que le client
regarde la fiche, l'ajout est refusé.

### Parcours vendeur (vendeur, responsable, direction)

Depuis l'écran de connexion : **« Se connecter en tant que vendeur »**, puis email, mot de passe et **code vendeur**
(un champ que seuls les employés ont). Le formulaire client refuse les comptes vendeur, et inversement.

| Écran | Ce qu'on y fait |
|---|---|
| Accueil | tuiles selon le rôle + **alerte automatique** « X produits en tension » |
| Stock du magasin | toutes les lignes du magasin, pastilles *Rupture* / *Bientôt en rupture*, filtre, recherche |
| Ajuster le stock | **réassort** (+n), **inventaire** (quantité comptée), **correction** (±n avec commentaire), historique |
| Nouvelle vente | client (ou client de passage), articles avec le stock du magasin, encaissement **CB ou espèces** |
| Commandes | toutes les commandes du magasin, filtre par statut, passage à l'étape suivante, annulation (remise en stock) |
| Clients | recherche, fiche avec habitudes d'achat (nb de commandes, total, panier moyen, envies) et historique |
| Gérer le catalogue | *responsable et direction* : créer / modifier un produit, prix d'achat et de vente, retirer de la vente, ajouter des tailles/couleurs |
| Tableau de bord | *responsable (son magasin) et direction (tous ou un au choix)* |

### Tableau de bord (direction)

<p align="center"><img src="docs/images/maquette_tableau_de_bord.png" alt="Maquette du tableau de bord fournie par le client" width="520"><br>
<i>Maquette fournie par le client (Annexe 4), reproduite dans l'application.</i></p>

- Période : aujourd'hui, 7 derniers jours, ce mois-ci, cette année ; filtre par magasin (direction).
- 8 indicateurs avec évolution par rapport à la période précédente : chiffre d'affaires, panier moyen,
  commandes, taux de rupture, marge, clients actifs, clients fidèles, nouveaux clients.
- Graphiques : évolution du CA, CA par univers (anneau), rentabilité CA / marge par univers,
  meilleures ventes, CA par magasin, santé des stocks, produits « qui dorment en rayon ».

---

## 3. Exigences du cahier des charges

✅ = fait et testé (tests automatiques et/ou démonstration dans l'émulateur).

### Communes

| Réf. | Exigence | État | Où |
|---|---|---|---|
| EF-T-01 | Deux espaces distincts selon le profil | ✅ | `auth/Connexion` (clients) et `auth/ConnexionVendeurActivity` (employés) |
| EF-T-02 | Cohérence des données dans les deux sens | ✅ | une seule base, stock relu à chaque ouverture, aucune copie locale |
| EF-T-03 | Création de compte et authentification | ✅ | `auth/InscriptionActivity`, `data/CompteDao` |
| EF-T-04 | Rôles et droits d'accès | ✅ | `model/Role`, contrôle `exiger(...)` à l'ouverture de chaque écran |
| EF-T-05 | Catalogue par univers et catégories | ✅ | `CatalogueActivity` |
| EF-T-06 | Variantes taille/couleur avec leur propre stock | ✅ | `FicheProduitActivity`, tables `VARIANT` et `STOCK` |

### Espace client

| Réf. | Exigence | État |
|---|---|---|
| EF-C-01 | Inscription, connexion, mot de passe oublié (code à 6 chiffres, 24 h, usage unique) | ✅ |
| EF-C-02 | Parcourir par univers et catégorie | ✅ |
| EF-C-03 | Rechercher un produit | ✅ |
| EF-C-04 | Filtrer : taille, couleur, prix, marque, disponibilité | ✅ |
| EF-C-05 | Fiche produit détaillée (avec avis) | ✅ |
| EF-C-06 | Disponibilité en temps réel, par magasin | ✅ |
| EF-C-07 | Choisir une variante avant l'achat | ✅ |
| EF-C-08 | Panier (articles en rupture refusés) | ✅ |
| EF-C-09 | Passer commande et payer (paiement simulé) | ✅ |
| EF-C-10 | Suivre le statut d'une commande | ✅ |
| EF-C-11 | Historique d'achats | ✅ |
| EF-C-12 | Liste d'envies (favoris) | ✅ |
| EF-C-13 | Note et avis (réservé aux produits achetés) | ✅ |
| EF-C-14 | Gérer son profil | ✅ |

### Espace vendeur

| Réf. | Exigence | État |
|---|---|---|
| EF-V-01 | Authentification employé avec rôle et code vendeur | ✅ |
| EF-V-02 | Stock en temps réel | ✅ |
| EF-V-03 | Ajuster le stock : réassort, inventaire, correction | ✅ |
| EF-V-04 | Alertes de seuil et de rupture | ✅ |
| EF-V-05 | Créer et suivre une commande | ✅ |
| EF-V-06 | Faire évoluer le statut | ✅ |
| EF-V-07 | Encaisser, choisir le mode de paiement (simulé) | ✅ |
| EF-V-08 | Fiche et historique d'un client | ✅ |
| EF-V-09 | Gérer le catalogue (profils habilités) | ✅ |
| EF-V-10 | Tableaux de bord selon le rôle | ✅ |

### Tableaux de bord

| Réf. | Exigence | État |
|---|---|---|
| EF-D-01 | Indicateurs clés : CA, panier moyen, commandes, rupture | ✅ |
| EF-D-02 | Évolution du CA, période au choix | ✅ |
| EF-D-03 | CA par univers sportif | ✅ |
| EF-D-04 | Meilleures ventes | ✅ |
| EF-D-05 | CA / marge par rayon | ✅ |
| EF-D-06 | CA par magasin | ✅ |
| EF-D-07 | Santé des stocks | ✅ |
| EF-D-08 | Filtres période et magasin | ✅ |

### Exigences non fonctionnelles

| Réf. | Exigence | Comment c'est tenu |
|---|---|---|
| ENF-01 | Fiabilité, zéro survente | retrait du stock par `UPDATE … WHERE QUANTITE >= n` dans une **transaction** : si un seul article manque, toute la vente est annulée |
| ENF-02 | Ergonomie | 4 onglets côté client, tuiles côté vendeur, messages clairs (« Stock insuffisant », « Connecte-toi d'abord ») |
| ENF-03 | Sécurité | mots de passe hachés **bcrypt**, **code vendeur** exigé pour l'espace vendeur, requêtes préparées (pas d'injection SQL), droits vérifiés à chaque écran, compte MySQL applicatif sans droits d'administration |
| ENF-04 | RGPD | consentement obligatoire et daté, suppression du compte par le client, commandes anonymisées, aucune donnée gardée sur le téléphone |
| ENF-05 | Performance | requêtes en arrière-plan, écran jamais bloqué, réponses obsolètes ignorées |
| ENF-06 | Robustesse | erreurs interceptées et expliquées, base injoignable signalée sans planter |
| ENF-07 | Maintenabilité | code découpé (données / règles / écrans), commenté en français |
| ENF-08 | Évolutivité | une classe d'accès aux données par domaine, mises en page réutilisables |
| ENF-09 | Lisibilité | couleurs et tailles de la charte, styles centralisés dans `styles.xml`, vérifiée sur petit écran et avec une grande police |

---

## 4. Charte graphique

<p align="center"><img src="docs/images/lignes_vitesse.png" alt="Lignes de vitesse" width="110"></p>

| Élément | Application dans l'appli |
|---|---|
| **Logo** (Annexe 2) | écran de connexion et en-tête du catalogue, toujours sur fond clair |
| **Lignes de vitesse** (Annexe 3) | icône de l'application, filigrane des fiches produit, bannière d'accueil et en-têtes navy (compte, espace vendeur, tableau de bord) |
| **Navy** `#0D2742` | textes principaux, en-têtes de l'espace vendeur |
| **Bleu** `#1E6FD9` | couleur de marque, liens, boutons secondaires, choix sélectionné |
| **Turquoise** `#11C2C2` | accents, marge dans les graphiques |
| **Orange** `#FF6B2C` | actions (boutons), prix, alertes de stock |
| **Fond clair** `#F7F9FC`, gris `#E3E9F2` / `#5A6B80` | fonds, séparateurs, textes secondaires |
| **Illustrations** | une icône par rayon et un dégradé par univers (`ui/Visuel.java`), car la base n'a pas de photos ; icônes Material de Google (licence Apache 2.0), basket dessinée pour Sporteo |
| **Police Poppins** (Annexe 1) | partout : textes, boutons et titres (SemiBold, Bold), graphiques du tableau de bord ; les 5 graisses de la charte sont dans `res/font` (licence libre OFL, `docs/polices/`) |
| **Ton** | proche, clair, honnête : « Connecte-toi pour garder tes envies », « Tes articles t'attendent au magasin » |

Toutes les couleurs sont dans `app/src/main/res/values/colors.xml`, tous les styles dans `styles.xml`,
la police dans `res/font/poppins.xml` et `values/typographie.xml`.

---

## 5. Architecture

```
 Téléphone Android (Java)                                PC
 ┌───────────────────────────────┐                ┌─────────────────────────┐
 │ Écrans (Activity + XML)       │                │ MySQL 8.4               │
 │   ↓ appellent                 │   JDBC         │ (Docker ou WAMP)        │
 │ Accès aux données (…Dao)      │ ─────────────► │ base « sporteo »        │
 │   ↓ utilisent                 │  port 3306     │ compte « sporteo_app »  │
 │ Règles métier (metier/, model)│                └─────────────────────────┘
 └───────────────────────────────┘
```

L'application se connecte **directement** à MySQL en JDBC (pilote MySQL Connector/J 5.1.49), comme vu en cours.
Toute requête part **en arrière-plan** (Android interdit le réseau sur l'écran), puis le résultat revient à l'écran.

### Où trouver quoi

```
app/src/main/java/fr/sio/sporteo/
├── auth/        Connexion client, connexion vendeur, inscription, mot de passe oublié
├── client/      Compte, profil, panier, commandes, envies
├── vendeur/     Espace vendeur, stock, ajustement, vente, commandes, clients, gestion du catalogue
├── direction/   Tableau de bord
├── commande/    Détail d'une commande (partagé client / vendeur)
├── data/        Toutes les requêtes SQL, un fichier par domaine (CatalogueDao, StockDao, CommandeDao…)
├── metier/      Session, contrôles de saisie, formats (prix, dates), règles de stock
├── model/       Objets métier : Produit, Commande, StatutCommande, Role, Periode…
├── ui/          Écran de base, listes réutilisables, illustrations, graphiques (courbe, anneau, barres)
├── CatalogueActivity.java, FicheProduitActivity.java   (Mission 2)
app/src/main/res/          mises en page, couleurs, styles, logos
app/Script bdd/            scripts SQL (voir § 6)
app/src/test/              tests automatiques (voir § 8)
docker/ · docker-compose.yml   base MySQL + phpMyAdmin
outils/generer_historique.py   génère l'historique de ventes des tableaux de bord
```

### Règles importantes du code

- **Jamais de stock gardé en mémoire** : la fiche produit, le panier et l'écran Stock relisent la base.
- **Transactions « tout ou rien »** (`BaseDeDonnees.enTransaction`) pour les ventes, commandes, ajustements et
  annulations : stock, commande et historique sont toujours d'accord.
- **Mises à jour relatives** (`QUANTITE = QUANTITE + 5`) : deux vendeurs qui modifient en même temps ne
  s'écrasent pas.
- **Panier contrôlé en base** (`RegleStock.refusPanier`) : jamais plus que le stock du magasin le mieux fourni.
- **Prix relus en base au moment de la vente** (prix de vente et prix d'achat, pour une marge exacte).
- **Un produit vendu n'est jamais supprimé** : il est retiré de la vente (`ACTIF_PRODUIT = 0`).

---

## 6. Base de données

Scripts dans `app/Script bdd/`, à importer **dans cet ordre** :

| Ordre | Fichier | Contenu |
|---|---|---|
| 1 | `sporteo_mlr1.sql` | structure complète (MLR de l'équipe, 17 tables) + jeu de test ; crée le compte MySQL `sporteo_app` |
| 2 | `jeu_test_mission1.sql` | comptes complémentaires (codes de mot de passe oublié valide et expiré) |
| 3 | `compte_admin.sql` | compte administrateur **root / root** (rôle direction) |
| 4 | `code_vendeur.sql` | colonne `EMPLOYE.CODE_VENDEUR`, vide (à lancer avec le compte `root` de MySQL) |
| 4 bis | `codes_vendeur.local.sql` | **codes vendeur des comptes de test. Fichier non versionné** (`.gitignore`) : il reste sur le PC et se transmet au groupe en main propre |
| 5 | `historique_ventes.sql` | ~1 an de ventes pour les tableaux de bord (dates relatives au jour de l'import), 5 clients de plus ; **ne touche pas au stock** |
| 6 *(facultatif)* | `catalogue_enrichi.sql` | 35 produits de plus avec leur stock ; **fausse les chiffres de la démo Mission 3**, à ne pas importer pour une review |

Docker importe les scripts 4 et 4 bis tout seul. Base déjà créée : pas besoin de tout effacer, il suffit de les lancer.

```powershell
docker exec sporteo-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" < /sql-sporteo/code_vendeur.sql'
docker exec sporteo-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" < /sql-sporteo/codes_vendeur.local.sql'
```

### Comptes de test

| Identifiant | Mot de passe | Rôle | Magasin |
|---|---|---|---|
| `emma.leroy@example.com` | `password` | cliente | – |
| `sophie.bernard@sporteo.test` | `password` | vendeuse | Paris |
| `lucas.petit@sporteo.test` | `password` | vendeur | Lyon |
| `paul.durand@sporteo.test` | `password` | responsable | Paris |
| `nina.garcia@sporteo.test` | `password` | responsable | Lyon |
| `claire.martin@sporteo.test` | `password` | direction | tous, au choix |
| `root` | `root` | direction (admin) | tous, au choix |

Client : bouton **« Se connecter »**. Tous les autres : bouton **« Se connecter en tant que vendeur »**, avec en plus
leur **code vendeur**. Les codes ne sont pas écrits ici : ils sont dans `app/Script bdd/codes_vendeur.local.sql`,
fichier gardé sur le PC et ignoré par Git. Pour donner un code à un employé, dans phpMyAdmin :
`UPDATE EMPLOYE SET CODE_VENDEUR = 'XX1234' WHERE ID_UTILISATEUR = …;`

Codes de mot de passe oublié du jeu de test : `lea.simon@example.com` → **222222** (valable), `hugo.moreau@example.com` → **111111** (expiré).

> `root / root` est un compte de développement : à changer avant toute démonstration publique.

---

## 7. Installation

### 7.1 Le fichier `.env` (identifiants, jamais envoyé sur Git)

Créer un fichier **`.env`** à la racine du projet (à côté de `docker-compose.yml`) :

```properties
# Appli Android : 10.0.2.2 avec Docker | 127.0.0.1 avec WAMP + tunnel adb | IP du PC pour un vrai téléphone
DB_HOTE=10.0.2.2
DB_PORT=3306
DB_BASE=sporteo
DB_UTILISATEUR=sporteo_app
DB_MOT_DE_PASSE=mot_de_passe_du_compte_sporteo_app

# Docker uniquement
MYSQL_ROOT_PASSWORD=un_mot_de_passe_root_local
PMA_PORT=8081
# « oui » = importer aussi catalogue_enrichi.sql (fausse la démo Mission 3)
DONNEES_ENRICHIES=non
```

Gradle lit ce fichier et place les valeurs dans `BuildConfig`. Après une modification : **Sync Gradle**, puis Run.
Le mot de passe de `sporteo_app` est celui du script `sporteo_mlr1.sql` (demander au groupe).

### 7.2 La base : Docker (recommandé) ou WAMP

**Docker Desktop** (Windows) :

```powershell
wsl --install --no-distribution          # PowerShell administrateur, une seule fois, puis redémarrer
winget install -e --id Docker.DockerDesktop
```

Ouvrir Docker Desktop (« Engine running »), arrêter le MySQL de WAMP, puis dans le dossier du projet :

```powershell
docker compose up -d       # crée MySQL + phpMyAdmin et importe les scripts au premier lancement
docker compose ps          # attendre « healthy »
docker compose down -v     # tout effacer pour repartir de la base de démo
```

phpMyAdmin : http://localhost:8081 (utilisateur `root`, mot de passe `MYSQL_ROOT_PASSWORD` du `.env`).

**WAMP** (MySQL 8.4) : ajouter `mysql_native_password=ON` dans `my.ini` (section `[mysqld]`), redémarrer MySQL,
importer les scripts 1 à 5 dans phpMyAdmin, mettre `DB_HOTE=127.0.0.1` dans `.env`.

### 7.3 Relier l'émulateur à la base

| Base | `DB_HOTE` | Tunnel adb |
|---|---|---|
| Docker | `10.0.2.2` | inutile |
| WAMP | `127.0.0.1` | obligatoire (le pare-feu bloque `10.0.2.2:3306` vers WAMP) |

Tunnel (WAMP seulement, à refaire à chaque redémarrage de l'émulateur) :

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:3306 tcp:3306
```

### 7.4 Lancer

1. Docker Desktop ouvert (ou WAMP vert, jamais les deux).
2. Émulateur allumé (+ tunnel si WAMP).
3. Android Studio : **Run** (configuration `app`). Sur Android 17, accepter l'autorisation « appareils à proximité ».

---

## 8. Tests

### 8.1 Tests automatiques (71 tests)

```powershell
.\gradlew.bat testDebugUnitTest
```

Ils sont écrits pour être compris sans être développeur : chaque test porte un nom en français
(« onNeVendPasUnArticleEnRupture ») et un commentaire qui dit ce qu'il vérifie.

| Fichier | Ce qu'il vérifie |
|---|---|
| `metier/ValidationTest` | emails, mots de passe, codes postaux, prix, quantités |
| `metier/FormatEtStockTest` | affichage des prix et évolutions, inventaire, tension / rupture, règle du panier |
| `model/ReglesMetierTest` | droits de chaque rôle, étapes d'une commande, périodes du tableau de bord |
| `data/CatalogueDemoTest` | **démo Mission 2** : 7 univers, Running = 3 produits, « chaussures » = 3, produit retiré invisible, Road Pro 42 Noir (Lyon 4 / Paris 8), Run Light 42 Bleu en rupture, filtres |
| `data/StockDemoTest` | **démo Mission 3** : Paris 17 lignes dont 5 en tension, Lyon 10 lignes dont 1 rupture, réassort +5, inventaire, « Stock insuffisant » |
| `data/CommandeTest` | commande en ligne, vente en magasin, **zéro survente**, tout ou rien, annulation qui remet en stock, étapes de statut |
| `data/PanierTest` | **rupture refusée dans le panier**, limite du stock, bouton + limité, tailles épuisées |
| `data/CompteTest` | connexion root/root, **code vendeur** (bon, faux, d'un collègue, client refusé), rôles, magasins, bcrypt, inscription, codes valable / expiré |
| `data/TableauDeBordTest` | cohérence des chiffres : panier moyen, somme des univers = CA, somme des magasins = CA, courbe, taux de rupture |

Les tests qui parlent à la base sont **ignorés** (et non en échec) si la base n'est pas lancée, et ceux qui
modifient des données le font dans une transaction **annulée à la fin** : la base de démo n'est jamais abîmée.

### 8.2 Démo de review (à faire à la main dans l'émulateur)

| Action | Résultat attendu |
|---|---|
| Univers Running | 3 produits : Chaussures Road Pro, Chaussures Run Light, T-shirt Respirant |
| Recherche « chaussures » | 3 produits |
| « Coupe-vent Running 2024 » | introuvable (produit retiré) |
| Road Pro, 42, Noir | « Sporteo Lyon Part-Dieu : 4 en stock · Sporteo Paris Centre : 8 en stock » |
| Run Light, 42, Bleu | taille barrée, encadré « Rupture de stock », rupture dans les deux magasins, bouton bloqué |
| Raquette Pure Drive, 4 fois « Ajouter au panier » | le 4e ajout est refusé : 3 au maximum |
| Sophie sur « Se connecter » | refusé : passer par « Se connecter en tant que vendeur » |
| Sophie, un code faux puis son code | refusé, puis accès à l'espace vendeur |
| Sophie : Stock | 17 lignes dont 5 en tension |
| Sophie : réassort +5 sur Run Light 42 Bleu | la rupture disparaît, la fiche client affiche 5 à Paris |
| Retirer plus que le stock | « Stock insuffisant », stock inchangé |
| Emma : panier → payer | commande « Payée », visible par le vendeur du magasin de retrait |
| root : Tableau de bord | indicateurs et graphiques remplis pour chaque période |

Après une démo, `docker compose down -v` puis `docker compose up -d` remet la base dans son état initial.

---

## 9. Organisation de l'équipe

- **Méthode** : agile, sprints de 2 semaines, point hebdomadaire et review avec démonstration (consignes du client).
- **Trello** : https://trello.com/b/EHfWGns2/sporteo-ap (backlog des exigences, sprint en cours, fichiers partagés).
- **Missions** : Mission 1 connexion et comptes, Mission 2 catalogue client, Mission 3 stock vendeur, puis panier,
  commandes, vente en magasin et tableaux de bord.
- **Git** : `git pull` avant de commencer, commits courts et en français, `git push` en fin de séance.
  Ne jamais committer `.env`.

---

## 10. Limites connues et suites possibles

| Sujet | Aujourd'hui | Suite possible |
|---|---|---|
| Paiement | simulé (hors périmètre du cahier des charges) | prestataire de paiement réel |
| Email du code « mot de passe oublié » | affiché à l'écran (envoi simulé) | envoi par un serveur de mail |
| Photos produits | illustration par rayon (la colonne `IMAGE_PRODUIT` est vide) | ajouter les photos et les charger |
| Connexion directe à MySQL | choix du cours, adapté au réseau local | API serveur pour un usage sur Internet |
| Version ordinateur | hors périmètre | site web de l'enseigne (encadré séparément) |
