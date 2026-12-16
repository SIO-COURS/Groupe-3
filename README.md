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
11. [Lire et présenter le code](#11-lire-et-présenter-le-code-vs-code-ou-android-studio)
12. [Récupérer la dernière version](#12-récupérer-la-dernière-version-à-faire-après-chaque-git-pull)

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

<p align="center"><img src="docs/images/captures_client.jpg" alt="Écrans client : accueil, catégories, feuille de filtres, résultat filtré, fiche produit, inscription, retour à la connexion, mon magasin" width="760"><br>
<i>Espace client : accueil, catégories en photos, feuille « Filtrer », casques filtrés par taille et couleurs, fiche
produit (prix TTC, HT et TVA), création de compte confirmée puis retour à la connexion, choix du magasin.<br>
Les données personnelles sont masquées sur toutes les captures.</i></p>

### Parcours client

1. **Connexion** ou **« Continuer sans compte »** (un visiteur peut tout parcourir).
2. **Accueil** façon grande enseigne de sport : carte « Ton magasin » (horaires, bouton Changer), les 7 sports
   en photo, les produits les mieux notés et les nouveautés.
3. **Catalogue de vrais produits** en 3 niveaux : sport (univers) → catégorie → **sous-catégorie**
   (ex. *Cyclisme › Casques › Casques VTT*), soit 7 univers, 25 catégories, 68 sous-catégories et
   **354 produits réels de 69 marques** (Nike, Asics, Hoka, Kiprun, Garmin, Nakamura, Van Rysel, Giro, Arena,
   Wilson, Babolat, The North Face…), chacun avec **sa photo officielle** sur fond blanc.
4. **Recherche** sur plusieurs mots à la fois (« casque vtt », « running femme ») dans le nom, la marque, le public
   et les rayons, avec la liste des rayons trouvés.
5. **Filtres sur toutes les catégories** (bouton à droite de la recherche, présent partout, accueil compris) :
   **sport → catégorie → sous-catégorie**, **prix mini et maxi** (curseur), public, marque, taille, couleur, note
   minimum, « en stock », « en stock dans mon magasin ». On peut cocher **plusieurs marques, tailles et couleurs**.
   Seules les valeurs qui existent dans le rayon sont proposées, et le bouton annonce en direct le nombre de
   produits (« Voir 24 produits »). Chaque filtre actif s'affiche en pastille au-dessus de la liste : un geste l'enlève.
   **Tri** : pertinence, prix croissant, prix décroissant, mieux notés, nouveautés.
6. **Fiche produit** : grande photo officielle (créditée à la marque), rayon complet et référence, **prix TTC
   détaillé en HT + TVA**, choix taille puis couleur (seules les combinaisons qui existent),
   **disponibilité par magasin relue en base** (« Ton magasin » en premier), avis clients, bouton ♡ « envie ».
7. **Panier** : photos, quantités modifiables, **magasin préféré proposé d'office** pour le retrait, disponibilité de
   chaque article dans ce magasin. **Un article en rupture de stock ne peut pas y entrer** (voir ci-dessous).
8. **Paiement simulé** par carte, puis **suivi** : Payée → Préparée → Remise au client. Le détail affiche
   « dont X € HT + Y € de TVA ».
9. **Création de compte en 3 temps** (sécurité) : le formulaire (téléphone, adresse, date de naissance,
   **magasin préféré** proposé selon le code postal), une **fenêtre de confirmation** qui récapitule, puis
   **retour à l'écran de connexion** avec un message « Ton compte est créé, n° client 000007 » et l'email
   prérempli. **Pas de connexion automatique** : il faut saisir son mot de passe.
10. **Mon compte** : numéro client, mes commandes, mes envies, **mon magasin** (distance de chaque magasin),
    **mes informations** complètes (nom, téléphone, date de naissance, adresse, email, mot de passe),
    **supprimer mon compte** (RGPD).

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

**Chaque vendeur est rattaché à son magasin** et ne voit que lui : son stock, ses commandes, ses clients (ceux qui l'ont
choisi comme magasin) et uniquement les achats faits chez lui. Seule la direction choisit
le magasin consulté.

<p align="center"><img src="docs/images/captures_vendeur.jpg" alt="Écrans vendeur : accueil, stock, commandes, fiche client, catalogue, pilotage" width="760"><br>
<i>Espace vendeur : accueil avec l'alerte de stock, stock en tension, commandes rangées par jour, fiche client par
numéro (données personnelles masquées), catalogue HT / TVA, pilotage.</i></p>

| Écran | Ce qu'on y fait |
|---|---|
| Accueil | tuiles selon le rôle + **alerte automatique** « X articles en tension » (un article = une taille et une couleur) |
| Stock du magasin | pensé pour ~100 lignes en tension : **puces En tension / En rupture / Tout avec leur nombre**, puces par sport, recherche (nom, référence, taille, couleur), tri **plus urgent d'abord**, par rayon (avec intertitres) ou par nom, photo, rayon et **quantité conseillée à commander** sur chaque ligne |
| Ajuster le stock | **réassort** (+n), **inventaire** (quantité comptée), **correction** (±n avec commentaire), historique |
| Nouvelle vente | client cherché par **n° client**, nom, email ou téléphone (ou client de passage), articles avec le stock du magasin, encaissement **CB ou espèces** |
| Commandes | commandes **de son magasin**, puce « À traiter », filtre par statut, recherche par n° de commande ou de client, **ordre chronologique** (plus récentes ou plus anciennes d'abord) avec un **intertitre par jour** ; **pas de montant affiché**, seulement le nombre d'articles |
| Clients | clients **de son magasin**, identifiés par leur **numéro client** à 6 chiffres, téléphone ; fiche sans montants : coordonnées, magasin préféré, nombre de commandes ici, envies, historique |
| Catalogue | *tous les employés* : consultation filtrée par sport, statut (en vente, retirés) et recherche, prix **HT + TVA = TTC** ; *responsable et direction* : créer / modifier un produit (prix de vente HT, taux de TVA, prix d'achat, marge calculée en direct, public, **adresse web de la photo**), retirer de la vente, ajouter des tailles/couleurs |
| Mon compte | ses informations, son mot de passe |
| Tableau de bord | *responsable (son magasin) et direction (tous ou un au choix)* |

### Tableau de bord (direction)

<p align="center"><img src="docs/images/maquette_tableau_de_bord.png" alt="Maquette du tableau de bord fournie par le client" width="520"><br>
<i>Maquette fournie par le client (Annexe 4), reproduite dans l'application.</i></p>

- Période : aujourd'hui, 7 derniers jours, ce mois-ci, cette année ; filtre par magasin (direction).
- 8 indicateurs : chiffre d'affaires, panier moyen, commandes, taux de rupture, marge, clients actifs,
  clients fidèles, nouveaux clients.
- **Chiffres cohérents** : chiffre d'affaires, panier moyen et marge sont **hors taxes** (la TVA n'est pas à
  l'enseigne), la marge vaut prix de vente HT − prix d'achat HT, et chaque évolution compare **à date** :
  le 2 décembre à 15 h, « ce mois-ci » est comparé au 1er–2 novembre à 15 h, pas au mois de novembre entier.
- Graphiques : évolution du CA, CA par univers (anneau), rentabilité CA / marge par univers,
  meilleures ventes, CA par magasin, santé des stocks, produits « qui dorment en rayon ».

### Retours de la review (décembre 2026)

| Retour | Ce qui a été fait |
|---|---|
| Un vendeur n'a accès qu'à son magasin | stock, commandes, clients, fiche client et disponibilités limités au magasin du vendeur |
| Filtrer et rechercher les articles par catégorie | feuille « Filtrer » présente partout (sport → catégorie → sous-catégorie, plusieurs marques, tailles et couleurs), puces par sport et par sous-catégorie, recherche multi-mots dans les rayons |
| Écran « en tension » pratique pour ~100 articles | compteurs, puces par sport, tri par urgence, quantité à commander |
| Commandes triées chronologiquement, par date | ordre au choix, intertitres « Aujourd'hui », « Hier », « Lundi 30 novembre » |
| Le vendeur ne voit que les achats des clients de son magasin | requêtes filtrées par magasin, fiche d'un client d'un autre magasin refusée |
| Identifier les clients par leur id | numéro client sur 6 chiffres partout, recherche par numéro |
| Ne pas afficher le prix de chaque commande client | côté vendeur, nombre d'articles à la place du montant, dans la liste comme dans le détail ; seule une commande à encaisser affiche son total |
| Numéro de téléphone des clients | champ obligatoire à l'inscription, modifiable, affiché sur la fiche |
| Filtrer le catalogue dans l'espace vendeur | écran Catalogue ouvert à tous les employés, filtres sport / statut / recherche |
| Sous-catégories (cyclisme > casque) | nouvelle table `SOUS_CATEGORIE` : univers › catégorie › sous-catégorie |
| Prix de vente HT + TVA | `PRIX_VENTE_HT` + `TAUX_TVA`, le TTC est une colonne calculée par MySQL |
| Images par lien internet | colonne `IMAGE_PRODUIT` (adresse https), chargées et mises en cache par l'appli |
| Données cohérentes dans le pilotage | indicateurs HT, comparaison à date, 2 ans d'historique simulé cohérent avec le stock |
| Plus d'images que d'icônes | photo officielle pour chaque produit ; sports, catégories et sous-catégories illustrés par leur produit phare |
| Vrais produits, belles photos, « comme Decathlon » | 354 modèles réels de 69 marques, avec la photo officielle de la marque sur fond blanc et le vrai prix |
| Filtrer par prix | curseur prix mini / maxi + tri par prix |
| Après l'inscription, pas de connexion automatique | confirmation puis retour à la connexion avec un message |
| Magasin préféré / proche dans le compte client | proposé selon le code postal, modifiable dans « Mon magasin » |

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
| EF-T-05 | Catalogue par univers, catégories et sous-catégories | ✅ | `CatalogueActivity` |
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
| **Photos** | la photo officielle de chaque produit, montrée entière sur fond blanc comme sur les sites des marques, chargée depuis son adresse web (`ui/Photo.java`, cache mémoire et disque) ; chaque sport et chaque rayon est illustré par son produit phare ; en attendant la photo ou sans réseau, l'icône du rayon sur le dégradé de son univers (`ui/Visuel.java`) ; icônes Material de Google (licence Apache 2.0) |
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
 │   ↓ utilisent                 │  port 3306     │ compte à droits limités │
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
├── metier/      Session, contrôles de saisie, formats (prix HT/TTC, dates, n° client, téléphone),
│                règles de stock, Proximite (magasin le plus proche d'un code postal)
├── model/       Objets métier : Produit, Commande, StatutCommande, Role, Periode, FiltreProduit, Magasin…
├── ui/          Écran de base, listes réutilisables, feuille « Filtrer », photos, illustrations,
│                graphiques (courbe, anneau, barres)
├── CatalogueActivity.java, FicheProduitActivity.java   (Mission 2)
app/src/main/res/          mises en page, couleurs, styles, logos
app/Script bdd/            scripts SQL (voir § 6)
app/src/test/              tests automatiques (voir § 8)
docker/ · docker-compose.yml   base MySQL + phpMyAdmin
outils/                    génération des données (voir § 6) :
  taxonomie.py               les sports, catégories, sous-catégories et leurs tailles
  produits_reels.py          les 354 vrais produits : marque, modèle, prix, photo officielle, coloris
  generer_donnees.py         écrit catalogue.sql et historique_ventes.sql
```

### Règles importantes du code

- **Jamais de stock gardé en mémoire** : la fiche produit, le panier et l'écran Stock relisent la base.
- **Transactions « tout ou rien »** (`BaseDeDonnees.enTransaction`) pour les ventes, commandes, ajustements et
  annulations : stock, commande et historique sont toujours d'accord.
- **Mises à jour relatives** (`QUANTITE = QUANTITE + 5`) : deux vendeurs qui modifient en même temps ne
  s'écrasent pas.
- **Panier contrôlé en base** (`RegleStock.refusPanier`) : jamais plus que le stock du magasin le mieux fourni.
- **Prix relus en base au moment de la vente** : prix HT, taux de TVA et prix d'achat sont recopiés dans la ligne
  de commande, pour une facture et une marge exactes même si le prix change ensuite.
- **Un produit vendu n'est jamais supprimé** : il est retiré de la vente (`ACTIF_PRODUIT = 0`).

---

## 6. Base de données

Scripts dans `app/Script bdd/`, à importer **dans cet ordre** (Docker le fait tout seul au premier lancement,
voir `docker/import_sporteo.sh`) :

| Ordre | Fichier | Contenu |
|---|---|---|
| 1 | `sporteo_mlr1.sql` | structure complète (18 tables) + référentiel : rôles, les 2 magasins (adresse, téléphone, horaires, position) ; crée le compte MySQL de l'appli, à droits limités |
| 2 | `comptes.sql` | les **5 comptes de test** (voir ci-dessous), mots de passe hachés bcrypt |
| 2 bis | `codes_vendeur.local.sql` | **codes vendeur des comptes de test. Fichier non versionné** (`.gitignore`) : il reste sur le PC et se transmet au groupe en main propre |
| 3 | `catalogue.sql` | *généré* : 7 univers, 25 catégories, 68 sous-catégories, 69 marques, 354 vrais produits avec leur photo officielle, 1 015 variantes, le stock des 2 magasins, les avis |
| 4 | `historique_ventes.sql` | *généré* : **2 ans de ventes** simulées jour après jour (dates relatives au jour de l'import), mouvements de stock, envies, paniers |

Ce qui a changé dans la structure :

- **Univers › Catégorie › Sous-catégorie › Produit** (`SOUS_CATEGORIE`, `PRODUIT.ID_SOUS_CATEGORIE`).
- **Prix** : `PRIX_VENTE_HT` + `TAUX_TVA` ; `PRIX_VENTE_TTC` est une **colonne calculée** par MySQL
  (`ROUND(HT × (1 + TVA / 100), 2)`), impossible à désynchroniser. Les lignes de commande gardent le prix HT,
  la TVA et le prix d'achat du jour de la vente.
- **Produit** : public (homme, femme, enfant, mixte), adresse web de la photo officielle et son crédit,
  date d'ajout (pour les nouveautés).
- **Comptes** : téléphone et ville de l'utilisateur, **magasin préféré du client** (`CLIENT.ID_MAGASIN_PREFERE`),
  magasin et **code vendeur** de l'employé (`EMPLOYE.ID_MAGASIN`, `EMPLOYE.CODE_VENDEUR`).

**Données cohérentes** : `outils/generer_donnees.py` simule deux ans de ventes jour après jour (caisse et en ligne,
saisons, environ 10 % de croissance par an). Chaque vente retire du stock, un réassort arrive
5 à 20 jours après le passage sous le seuil, certains articles sont en fin de série. Résultat : la somme des
mouvements redonne le stock affiché, et chaque magasin a **une centaine de lignes en tension**. Les dates
sont relatives au jour de l'import (« il y a 3 jours ») : le pilotage a toujours des chiffres pour aujourd'hui.
Lyon étant fermé le dimanche, l'import avance au samedi ce qui tomberait un dimanche dans ce magasin.
Le script donne toujours le même résultat (graine fixe) :

```powershell
python outils/generer_donnees.py
```

**Vrais produits et photos officielles** : chaque produit de `outils/produits_reels.py` est un modèle réel,
relevé en décembre 2026 avec son prix et sa photo sur le site de la marque ou de son distributeur officiel :
decathlon.fr (Kiprun, Van Rysel, Triban, Domyos…), intersport.fr (Nakamura, McKinley, Energetics…), nike.com,
arenasport.com et giro.com. **Seule l'adresse de la photo est enregistrée** : l'image reste chez la marque, qui en
garde les droits ; elle est créditée sous la photo de la fiche (« © Nike · photo officielle · nike.com »).
Usage pédagogique uniquement : avant toute diffusion publique de l'appli, il faudrait l'accord des marques
ou des photos propres à l'enseigne.

**Prix** : le prix HT est gardé à **4 décimales** pour que le TTC calculé par MySQL retombe exactement sur le
prix officiel (159,99 € TTC = 133,3250 € HT) ; l'appli l'affiche au centime, et la TVA affichée est calculée
sur ce HT arrondi : « 133,33 € HT + 26,66 € de TVA ».

### Comptes de test

5 comptes de démonstration : la direction, un vendeur et un client par ville.

| Compte | Rôle | Magasin |
|---|---|---|
| Direction | administrateur, tous les droits | tous, au choix |
| Vendeur de Paris | vendeur | Paris Centre |
| Vendeur de Lyon | vendeur | Lyon Part-Dieu |
| Client de Paris | client | magasin préféré : Paris |
| Client de Lyon | client | magasin préféré : Lyon |

**Les identifiants, mots de passe et codes vendeur ne sont pas écrits ici** (sécurité et RGPD) : ils se demandent au
groupe et se transmettent en main propre. Sur le PC, ils restent dans des fichiers ignorés par Git :

| Fichier (jamais sur Git) | Ce qu'il contient |
|---|---|
| `.env` | l'accès à la base de données (§ 7.1) |
| `app/Script bdd/codes_vendeur.local.sql` | les codes vendeur, importés dans la base par Docker |
| `admin.txt` | l'aide-mémoire des comptes de test |

Client : bouton **« Se connecter »**. Vendeurs et direction : bouton **« Se connecter en tant que vendeur »**, avec en
plus leur **code vendeur**. Base déjà créée : on peut importer les codes seuls.

```powershell
docker exec sporteo-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" < /sql-sporteo/codes_vendeur.local.sql'
```

Pour donner un code à un employé : remplir `EMPLOYE.CODE_VENDEUR` sur sa ligne, dans phpMyAdmin.

Mot de passe oublié : le code à 6 chiffres s'affiche à l'écran (envoi d'email simulé).

> Ce sont des comptes de développement, avec des personnes inventées : à changer avant toute mise en ligne.

---

## 7. Installation

### 7.1 Le fichier `.env` (identifiants, jamais envoyé sur Git)

Créer un fichier **`.env`** à la racine du projet (à côté de `docker-compose.yml`) :

```properties
# Appli Android : 10.0.2.2 avec Docker | 127.0.0.1 avec WAMP + tunnel adb | IP du PC pour un vrai téléphone
DB_HOTE=10.0.2.2
DB_PORT=3306
DB_BASE=sporteo
DB_UTILISATEUR=a_demander_au_groupe
DB_MOT_DE_PASSE=a_demander_au_groupe

# Docker uniquement
MYSQL_ROOT_PASSWORD=a_choisir_toi_meme
PMA_PORT=8081
```

Gradle lit ce fichier et place les valeurs dans `BuildConfig`. Après une modification : **Sync Gradle**, puis Run.
Le compte MySQL de l'appli et son mot de passe se demandent au groupe : ils ne sont pas écrits ici.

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

phpMyAdmin : http://localhost:8081 (compte administrateur de MySQL, mot de passe `MYSQL_ROOT_PASSWORD` du `.env`).

**WAMP** (MySQL 8.4) : ajouter `mysql_native_password=ON` dans `my.ini` (section `[mysqld]`), redémarrer MySQL,
importer dans phpMyAdmin `sporteo_mlr1.sql`, `comptes.sql`, `codes_vendeur.local.sql`, `catalogue.sql` puis
`historique_ventes.sql` (4 Mo : augmenter si besoin `upload_max_filesize` dans `php.ini`), mettre
`DB_HOTE=127.0.0.1` dans `.env`.

Les photos sont chargées depuis Internet : l'émulateur (ou le téléphone) doit avoir accès au réseau. Sans réseau,
l'appli affiche l'icône du rayon à la place.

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

### 8.1 Tests automatiques (106 tests)

```powershell
.\gradlew.bat testDebugUnitTest
```

Ils sont écrits pour être compris sans être développeur : chaque test porte un nom en français
(« onNeVendPasUnArticleEnRupture ») et un commentaire qui dit ce qu'il vérifie.

| Fichier | Ce qu'il vérifie |
|---|---|
| `metier/ValidationTest` | emails, mots de passe, codes postaux, prix, quantités, date de naissance avec ou sans « / », jamais dans le futur |
| `metier/FormatEtStockTest` | affichage des prix et évolutions (jamais « −0 % »), inventaire, tension / rupture, règle du panier, familles de tailles et réglette de prix des filtres |
| `metier/ProximiteEtFormatTest` | magasin le plus proche selon le code postal, distance Paris–Lyon, n° client sur 6 chiffres, téléphone, date de naissance, commandes rangées par jour, prix HT et taux de TVA |
| `model/ReglesMetierTest` | droits de chaque rôle, étapes d'une commande, périodes du tableau de bord et **comparaison à date**, libellés des mouvements de stock |
| `data/CatalogueDemoTest` | 7 univers avec photo, sous-catégories de *Cyclisme › Casques*, tout le catalogue a des photos, recherche dans les rayons, produit retiré invisible, Nike Pegasus 42 en 42 Noir (Paris 8 / Lyon 4), Asics Gel-Nimbus 28 en 42 Bleu en rupture, filtres prix / public / marque / note / taille / couleur, **filtres sur tout le catalogue et dans chaque rayon**, plusieurs marques et tailles à la fois, nombre annoncé = nombre affiché, tri par prix, **TTC = HT + TVA** |
| `data/StockDemoTest` | un vendeur ne voit que le stock de son magasin, **une centaine de lignes en tension par magasin**, somme des mouvements = stock, réassort, inventaire, « Stock insuffisant » |
| `data/ClientVendeurTest` | le vendeur de Paris ne voit que les clients et les achats de Paris, recherche par n° client, fiche d'un client de Lyon refusée, ordre chronologique, choix du magasin préféré |
| `data/CommandeTest` | commande en ligne, vente en magasin, **zéro survente**, tout ou rien, annulation qui remet en stock, étapes de statut |
| `data/PanierTest` | **rupture refusée dans le panier**, limite du stock, bouton + limité, tailles épuisées |
| `data/CompteTest` | les 5 comptes, connexion de la direction, **code vendeur** (bon, faux, client refusé), chaque vendeur rattaché à son magasin, chaque client a un magasin préféré et un téléphone, bcrypt, inscription **sans connexion automatique**, codes de mot de passe oublié valable / expiré |
| `data/TableauDeBordTest` | cohérence des chiffres : CA **hors taxes**, panier moyen, somme des univers = CA, somme des magasins = CA, courbe, taux de rupture sur les produits en vente, nouveaux clients par magasin, Lyon sans vente en caisse le dimanche, ventes aujourd'hui et cette semaine |

Les tests qui parlent à la base sont **ignorés** (et non en échec) si la base n'est pas lancée, et ceux qui
modifient des données le font dans une transaction **annulée à la fin** : la base de démo n'est jamais abîmée.

### 8.2 Démo de review (à faire à la main dans l'émulateur)

| Action | Résultat attendu |
|---|---|
| « Continuer sans compte » | accueil avec les 7 sports en photo, les mieux notés, les nouveautés |
| Cyclisme › Casques | casques Giro avec leur photo officielle, puces « Casques route », « Casques VTT », « Casques urbains et enfant » ; filtres et tri par prix |
| Recherche « casque vtt » | seulement les casques de VTT |
| Bouton « Filtrer » : Cyclisme, Casques, taille M, couleurs Noir et Bleu | le bouton annonce « Voir 4 produits », la liste en affiche 4, avec les pastilles « Taille M », « Noir » et « Bleu » à enlever d'un geste |
| « Veste coupe-vent de running 2024 » | introuvable (produit retiré de la vente) |
| Nike Pegasus 42, 42, Noir | prix 139,99 € TTC, soit 116,66 € HT + 23,33 € de TVA ; « Sporteo Paris Centre : 8 en stock · Sporteo Lyon Part-Dieu : 4 en stock » |
| Asics Gel-Nimbus 28, 42, Bleu | taille barrée, encadré « Rupture de stock », rupture dans les deux magasins, bouton bloqué |
| Pegasus 42 en 42 Noir, ajouter 9 fois | le 9e ajout est refusé : 8 au maximum (stock de Paris) |
| Créer un compte | fenêtre de confirmation, puis retour à la connexion avec « Ton compte est créé, n° client … », **sans être connecté** |
| Vendeur de Paris sur « Se connecter » | refusé : passer par « Se connecter en tant que vendeur » |
| Vendeur de Paris, un code faux puis son code | refusé, puis accès à l'espace vendeur de **Paris uniquement** |
| Vendeur de Paris : Stock | une centaine de lignes en tension, plus urgentes d'abord, quantité à commander |
| Vendeur de Paris : réassort +5 sur Gel-Nimbus 28 en 42 Bleu | la rupture disparaît, la fiche produit affiche 5 à Paris |
| Retirer plus que le stock | « Stock insuffisant », stock inchangé |
| Vendeur de Paris : Clients, chercher le n° du client de Paris puis celui du client de Lyon | le premier s'affiche, le second est introuvable : il est rattaché à Lyon |
| Vendeur de Paris : Commandes | rangées par jour, sans montant, puce « À traiter » |
| Client de Paris : panier → payer | magasin de Paris proposé d'office, commande « Payée », visible par le vendeur de Paris seulement |
| Direction : Tableau de bord | indicateurs HT et graphiques remplis pour chaque période, évolutions « à date » |

Après une démo, `docker compose down -v` puis `docker compose up -d` remet la base dans son état initial.

---

## 9. Organisation de l'équipe

- **Méthode** : agile, sprints de 2 semaines, point hebdomadaire et review avec démonstration (consignes du client).
- **Trello** : https://trello.com/b/EHfWGns2/sporteo-ap (backlog des exigences, sprint en cours, fichiers partagés).
- **Missions** : Mission 1 connexion et comptes, Mission 2 catalogue client, Mission 3 stock vendeur, puis panier,
  commandes, vente en magasin et tableaux de bord.
- **Git** : `git pull` avant de commencer, commits courts et en français, `git push` en fin de séance.
  Ne jamais committer `.env`, `codes_vendeur.local.sql` ni `admin.txt` : ils sont dans `.gitignore`.

---

## 10. Limites connues et suites possibles

| Sujet | Aujourd'hui | Suite possible |
|---|---|---|
| Paiement | simulé (hors périmètre du cahier des charges) | prestataire de paiement réel |
| Email du code « mot de passe oublié » | affiché à l'écran (envoi simulé) | envoi par un serveur de mail |
| Photos produits | photos officielles des marques, liées depuis leurs sites (elles peuvent changer d'adresse) et réservées à un usage pédagogique ; un produit = un coloris, sauf les 2 produits des tests | photos hébergées par l'enseigne, avec l'accord des marques |
| Magasin le plus proche | estimé à partir du département (préfecture), d'où « < 15 km » plutôt qu'une distance exacte | géolocalisation du téléphone ou adresse complète |
| Connexion directe à MySQL | choix du cours, adapté au réseau local | API serveur pour un usage sur Internet |
| Version ordinateur | hors périmètre | site web de l'enseigne (encadré séparément) |

---

## 11. Lire et présenter le code (VS Code ou Android Studio)

### 11.1 Où est le projet

Dans le dossier où vous avez fait le `git clone` du dépôt, le plus souvent `AndroidStudioProjects\Sporteo`.
Les trois endroits à connaître :

| Quoi | Où |
|---|---|
| **Le code Java** (écrans, requêtes SQL, règles) | `app/src/main/java/fr/sio/sporteo/` |
| Les mises en page des écrans (XML) | `app/src/main/res/layout/` |
| Les scripts de la base de données | `app/Script bdd/` |

Chaque fichier Java commence par un commentaire qui dit à quoi il sert, et chaque méthode importante a une
ligne d'explication juste au-dessus.

### 11.2 Avec VS Code (le plus simple pour lire)

1. Ouvrir VS Code, puis **Fichier › Ouvrir le dossier…** et choisir le dossier du projet (§ 11.1).
   Ou, dans un terminal PowerShell ouvert dans ce dossier :
   ```powershell
   code .
   ```
2. À gauche, l'**Explorateur** montre les vrais dossiers : dérouler `app › src › main › java › fr › sio › sporteo`.
3. Raccourcis utiles :

| Raccourci | Ce qu'il fait |
|---|---|
| `Ctrl + P` | ouvrir un fichier par son nom (taper `CommandeDao`) |
| `Ctrl + Shift + F` | chercher un mot dans tout le projet (ex. `enTransaction`) |
| `Ctrl + F` | chercher dans le fichier ouvert |
| `Ctrl + Shift + O` | aller à une méthode du fichier ouvert |
| `Ctrl + K` puis `Ctrl + 0` | replier toutes les méthodes pour voir le plan du fichier |

Facultatif : l'extension **« Extension Pack for Java »** (Microsoft) ajoute les couleurs et le `Ctrl + clic`
pour sauter vers une méthode. VS Code sert à **lire** le code : pour lancer l'appli, on reste sur Android Studio.

### 11.3 Avec Android Studio

Par défaut, Android Studio montre une vue « Android » qui regroupe les fichiers à sa façon : c'est pour ça qu'on
ne retrouve pas les dossiers.

1. Ouvrir le projet : **File › Open…** et choisir le dossier du projet (§ 11.1).
2. Afficher le panneau de gauche avec **`Alt + 1`**.
3. En haut de ce panneau, cliquer sur la liste **« Android »** et choisir **« Project »** : on voit alors les vrais
   dossiers, comme dans l'explorateur Windows.
4. Dérouler `app › src › main › java › fr.sio.sporteo`.
5. Raccourcis utiles :

| Raccourci | Ce qu'il fait |
|---|---|
| `Ctrl + Shift + N` | ouvrir un fichier par son nom |
| `Shift` deux fois | chercher partout (fichiers, classes, méthodes) |
| `Ctrl + Shift + F` | chercher un mot dans tout le projet |
| `Ctrl + clic` (ou `Ctrl + B`) | aller à la définition d'une méthode ou d'une classe |
| `Alt + F7` | voir où une méthode est utilisée |
| `Ctrl + F12` | plan du fichier ouvert (liste des méthodes) |

### 11.4 Quel fichier ouvrir pour expliquer quoi (oral)

Les chemins partent de `app/src/main/java/fr/sio/sporteo/`.

| Pour expliquer… | Ouvrir | Ce qu'il faut montrer |
|---|---|---|
| L'organisation du code | les dossiers `auth/`, `client/`, `vendeur/`, `direction/`, `data/`, `metier/`, `model/`, `ui/` | un dossier par espace, toutes les requêtes SQL dans `data/` (§ 5) |
| La connexion et la sécurité | `auth/Connexion.java`, `data/CompteDao.java` | `connecter`, `connecterVendeur` (code vendeur), `hacher` / `verifier` (bcrypt) |
| L'inscription sans connexion automatique | `auth/InscriptionActivity.java` | `valider` : contrôles, confirmation, retour à la connexion |
| Le catalogue, la recherche et les filtres | `CatalogueActivity.java`, `ui/FeuilleFiltres.java`, `data/CatalogueDao.java` | `where` construit la requête selon les filtres choisis |
| La disponibilité par magasin | `FicheProduitActivity.java`, `data/CatalogueDao.java` | `listerDispo` |
| Le panier qui refuse une rupture | `data/PanierDao.java`, `metier/RegleStock.java` | `ajouter`, `refusPanier` |
| Zéro survente (paiement, vente en caisse) | `data/CommandeDao.java`, `data/BaseDeDonnees.java` | `passerCommandeClient`, `creerVenteMagasin` dans `enTransaction` : tout ou rien |
| Le stock et le réassort | `vendeur/StockActivity.java`, `data/StockDao.java` | `listerEnTension`, `ajuster` |
| Un vendeur ne voit que son magasin | `data/ClientDao.java`, `metier/Session.java` | `rechercherClients`, `ficheClient`, `magasinActif` |
| Le tableau de bord | `direction/TableauDeBordActivity.java`, `data/TableauDeBordDao.java`, `model/Periode.java` | `indicateurs` (CA HT, marge), `precedent` (comparaison à date) |
| Prix HT + TVA = TTC | `app/Script bdd/sporteo_mlr1.sql`, `model/Produit.java` | la colonne calculée `PRIX_VENTE_TTC`, `getMontantTva` |
| D'où viennent les données | `outils/produits_reels.py`, `outils/generer_donnees.py` | les vrais produits, puis deux ans de ventes simulées |
| Les tests automatiques | `app/src/test/java/fr/sio/sporteo/` | un nom de test en français = une règle vérifiée (§ 8) |

---

## 12. Récupérer la dernière version (à faire après chaque `git pull`)

Le dépôt Git ne contient **pas la base de données**, seulement les **scripts SQL qui la fabriquent**
(`app/Script bdd/`). Après un `git pull` qui modifie ces scripts (nouveau catalogue, nouveaux comptes…), il faut
donc **reconstruire sa base** pour avoir exactement les mêmes données que le reste du groupe.

### 12.1 Ce qu'il faut avoir avant de commencer

| À avoir | Comment vérifier |
|---|---|
| **Docker Desktop installé et démarré** | l'icône Docker est dans la barre des tâches et Docker Desktop affiche « Engine running » (voir § 7.2 pour l'installer) |
| **WAMP arrêté** | WAMP et Docker utilisent tous les deux le port 3306 : jamais les deux en même temps |
| **Le fichier `.env`** à la racine du projet | voir § 7.1 (il n'est jamais sur Git, le demander au groupe) |
| **Le fichier `app/Script bdd/codes_vendeur.local.sql`** | il contient les codes vendeur : il n'est **pas sur Git** (RGPD), on se le passe en main propre (clé USB, message privé). Sans lui, la direction et les vendeurs ne peuvent pas entrer dans l'espace vendeur |
| **Une connexion Internet** sur le PC et l'émulateur | les photos des produits sont chargées depuis les sites des marques |
| **Android Studio** avec l'émulateur | voir § 7.4 |

### 12.2 Les étapes, dans l'ordre

Dans un terminal PowerShell ouvert dans le dossier du projet :

1. Récupérer le code et les scripts :
   ```powershell
   git pull
   ```
2. Vérifier que `app/Script bdd/codes_vendeur.local.sql` est bien là (sinon le récupérer **avant** l'étape 3).
3. Effacer l'ancienne base (le `-v` supprime les données de MySQL) :
   ```powershell
   docker compose down -v
   ```
4. Recréer la base : Docker importe tout seul les scripts dans l'ordre (structure, comptes, codes vendeur,
   catalogue, deux ans de ventes) :
   ```powershell
   docker compose up -d
   ```
5. Attendre la fin de l'import (une à deux minutes), jusqu'à voir « healthy » sur la ligne `sporteo-mysql` :
   ```powershell
   docker compose ps
   ```
6. Dans Android Studio : **Sync Gradle**, puis **Run**.
7. Se connecter avec un des comptes de test (§ 6, identifiants à demander au groupe) pour vérifier.

> Attention : `docker compose down -v` **efface tout ce qui a été fait dans sa base** (comptes créés à la main,
> commandes de test…). C'est voulu : tout le monde repart de la même base de démo.

### 12.3 Si ça ne marche pas

| Ce qu'on voit | La cause | Que faire |
|---|---|---|
| `failed to connect to the docker API` | Docker Desktop n'est pas lancé | ouvrir Docker Desktop, attendre « Engine running », recommencer l'étape 3 |
| `port is already allocated` ou `3306` déjà utilisé | WAMP (ou un autre MySQL) tourne encore | arrêter WAMP, puis `docker compose up -d` |
| L'appli dit que la base est injoignable | import pas terminé, ou mauvais `DB_HOTE` | attendre « healthy » (étape 5) ; avec Docker, `DB_HOTE=10.0.2.2` dans `.env` (§ 7.3) |
| Un vendeur ou la direction est refusé alors que le mot de passe est bon | pas de codes vendeur en base | mettre `codes_vendeur.local.sql` dans `app/Script bdd/` et refaire les étapes 3 à 5 |
| Les produits s'affichent avec une icône au lieu de la photo | pas d'Internet sur l'émulateur | vérifier la connexion du PC, redémarrer l'émulateur |
| Les anciens produits sont toujours là | la base n'a pas été reconstruite | refaire les étapes 3 à 5 (le `-v` est obligatoire) |

**Avec WAMP au lieu de Docker** : pas de commande `docker`. Dans phpMyAdmin, importer dans l'ordre
`sporteo_mlr1.sql` (il efface et recrée lui-même la base `sporteo`), `comptes.sql`, `codes_vendeur.local.sql`,
`catalogue.sql` et `historique_ventes.sql` (§ 6 et § 7.2).
