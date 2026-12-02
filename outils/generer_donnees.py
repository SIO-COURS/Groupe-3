# -*- coding: utf-8 -*-
"""
Génère les deux gros scripts de données de Sporteo :
  app/Script bdd/catalogue.sql          univers, catégories, sous-catégories, marques, produits avec photo,
                                        variantes, stock des 2 magasins, avis
  app/Script bdd/historique_ventes.sql  deux ans de ventes (magasin et en ligne), mouvements de stock, envies, paniers

Les ventes sont SIMULÉES jour après jour : chaque vente retire du stock, un réassort arrive quelques jours
après qu'un article passe sous son seuil d'alerte. Tout est donc cohérent : la somme des mouvements de stock
redonne le stock actuel, le chiffre d'affaires correspond aux commandes, les ruptures viennent des ventes.

Les dates sont RELATIVES au jour de l'import (CURDATE() - INTERVAL n DAY) : le pilotage a toujours des chiffres
pour « aujourd'hui », « cette semaine », « ce mois-ci ». Deux ans d'historique pour que « cette année » puisse
être comparée à l'an dernier à la même date, avec une croissance d'environ 10 % par an.

Lancer :  python outils/generer_donnees.py   (même résultat à chaque fois : graine fixe)
Prérequis : outils/photos_commons.json (créé par chercher_photos.py).
"""
import datetime
import json
import math
import os
import random
import sys
from decimal import Decimal, ROUND_HALF_UP

sys.path.insert(0, os.path.dirname(__file__))
from taxonomie import UNIVERS, TAILLES  # noqa: E402

random.seed(2026)
ICI = os.path.dirname(os.path.abspath(__file__))
BDD = os.path.join(ICI, '..', 'app', 'Script bdd')
with open(os.path.join(ICI, 'photos_commons.json'), encoding='utf-8') as f:
    PHOTOS = json.load(f)

TVA = Decimal('20.00')
JOURS = 730                                  # deux ans : « cette année » contre « l'an dernier à date »
AUJOURDHUI = datetime.date.today()
MAGASINS = (1, 2)
VENDEUR = {1: 2, 2: 3}                       # le vendeur de chaque magasin (comptes.sql)
CLIENTS = {4: {'magasin': 1, 'inscrit': 300, 'rythme': 11, 'pseudo': 'Léa D.'},
           5: {'magasin': 2, 'inscrit': 120, 'rythme': 13, 'pseudo': 'Hugo L.'}}
TICKETS_PAR_JOUR = {1: 8.0, 2: 6.0}          # ventes en caisse, en moyenne


# ============================================================================ outils SQL

def sql(v):
    if v is None:
        return 'NULL'
    if isinstance(v, (int, Decimal)):
        return str(v)
    if isinstance(v, float):
        return repr(v)
    if isinstance(v, Brut):
        return v.texte
    return "'" + str(v).replace('\\', '\\\\').replace("'", "''") + "'"


class Brut:
    """Expression SQL écrite telle quelle (ex. CURDATE() - INTERVAL 3 DAY)."""
    def __init__(self, texte):
        self.texte = texte


def inserts(table, colonnes, lignes, paquet=400):
    blocs = []
    for i in range(0, len(lignes), paquet):
        valeurs = ',\n'.join(' (' + ', '.join(sql(v) for v in ligne) + ')' for ligne in lignes[i:i + paquet])
        blocs.append(f'INSERT INTO {table} ({", ".join(colonnes)}) VALUES\n{valeurs};\n')
    return '\n'.join(blocs)


def quand(jours, minutes):
    """Une date « il y a n jours, à hh:mm » ; aujourd'hui : toujours avant l'heure de l'import."""
    if jours == 0:
        return Brut(f'NOW() - INTERVAL {max(5, 24 * 60 - minutes) // 4} MINUTE')
    return Brut(f"CURDATE() - INTERVAL {jours} DAY + INTERVAL '{minutes // 60}:{minutes % 60:02d}' HOUR_MINUTE")


# ============================================================================ prix

def ttc_de(ht):
    return (ht * (1 + TVA / 100)).quantize(Decimal('0.01'), ROUND_HALF_UP)


def ht_pour(ttc):
    """Le prix HT (2 décimales) qui redonne exactement ce prix TTC, ou None."""
    base = (ttc / (1 + TVA / 100)).quantize(Decimal('0.01'), ROUND_HALF_UP)
    for ecart in (Decimal('0'), Decimal('-0.01'), Decimal('0.01')):
        if ttc_de(base + ecart) == ttc:
            return base + ecart
    return None


def prix_rond(mini, maxi):
    """Un prix « commercial » (xx,99) entre mini et maxi, tiré au hasard (plus souvent vers le bas)."""
    p = math.exp(random.uniform(math.log(mini), math.log(maxi)))
    pas = 1 if p < 20 else 5 if p < 100 else 10 if p < 1000 else 50
    ttc = Decimal(max(pas, round(p / pas) * pas)) - Decimal('0.01')
    while ht_pour(ttc) is None:
        ttc -= 1
    return ttc


# ============================================================================ catalogue

class Produit:
    pass


univers_sql, categories_sql, sous_categories_sql, marques, produits, variantes = [], [], [], {}, [], []


def marque(nom):
    if nom not in marques:
        marques[nom] = len(marques) + 1
    return marques[nom]


def adresse(photo):
    """L'adresse de la miniature, sans les paramètres de suivi ajoutés par Commons."""
    url = photo['url'].split('?')[0]
    assert len(url) <= 500, url
    return url


def credit(photo):
    return f"{photo['auteur']} · {photo['licence']} · Wikimedia Commons"[:255]


def choisir_tailles(cle, public):
    toutes = TAILLES[cle]
    if cle == 'pointures':
        debut = random.randint(0, 2) if public == 'Femme' else random.randint(1, 3)
        return toutes[debut:debut + random.randint(5, 6)]
    if cle == 'vetements':
        debut = random.randint(0, 1)
        return toutes[debut:debut + random.randint(4, 5)]
    if len(toutes) > 3:
        debut = random.randint(0, len(toutes) - 3)
        return toutes[debut:debut + random.randint(3, len(toutes) - debut)]
    return toutes


def description(sc, nom_marque, points):
    choix = random.sample(points, min(3, len(points)))
    liste = choix[0] if len(choix) == 1 else ', '.join(choix[:-1]) + ' et ' + choix[-1]
    return f"{sc['base']} signé {nom_marque}. Points forts : {liste}. Testé et approuvé par nos vendeurs en magasin."


id_produit = 0
id_variante = 0
id_categorie = 0
id_sous_categorie = 0
for id_univers, (nom_univers, _, categories) in enumerate(UNIVERS, start=1):
    photo_univers = PHOTOS['univers'].get(nom_univers)
    univers_sql.append((id_univers, nom_univers, photo_univers and adresse(photo_univers),
                        photo_univers and credit(photo_univers)))
    for nom_categorie, sous_categories in categories:
        id_categorie += 1
        categories_sql.append((id_categorie, id_univers, nom_categorie))
        for sc in sous_categories:
            id_sous_categorie += 1
            sous_categories_sql.append((id_sous_categorie, id_categorie, sc['nom']))
            photos = PHOTOS['rayons'].get(nom_univers + ' / ' + sc['nom'], [])
            combinaisons = [(m, p) for m in sc['modeles'] for p in sc['public']]
            if sc['nom'] == 'Chaussures route':
                # Les 2 produits fixes des tests passent en premier (leur nom est donné plus bas)
                combinaisons = [('Road Pro', 'Homme'), ('Run Light', 'Homme')] + combinaisons
            # Jusqu'à 8 produits par sous-catégorie ; s'il y a moins de photos, elles resservent.
            combien = min(len(combinaisons), 8)
            for rang, (modele, public) in enumerate(combinaisons[:combien]):
                id_produit += 1
                p = Produit()
                p.id, p.univers, p.sous_categorie, p.sc = id_produit, nom_univers, id_sous_categorie, sc
                p.public = public
                genre = f' {public.lower()}' if len(sc['public']) > 1 and public != 'Mixte' else ''
                p.nom = f"{sc['base']}{genre} {modele}"
                nom_marque = random.choice(sc['marques'])
                p.ttc = prix_rond(*sc['prix'])
                p.actif = 1
                p.age = random.randint(0, 420)
                # Produits fixes, utilisés par les tests automatiques et les démos (README)
                if sc['nom'] == 'Chaussures route' and rang == 0:
                    p.nom, nom_marque, p.ttc, p.public, p.age = \
                        'Chaussures de running route homme Road Pro', 'Nike', Decimal('129.90'), 'Homme', 400
                if sc['nom'] == 'Chaussures route' and rang == 1:
                    p.nom, nom_marque, p.ttc, p.public, p.age = \
                        'Chaussures de running route homme Run Light', 'Asics', Decimal('99.90'), 'Homme', 400
                p.marque = marque(nom_marque)
                p.ht = ht_pour(p.ttc)
                p.achat = (p.ht * Decimal(random.uniform(0.42, 0.6))).quantize(Decimal('0.01'))
                p.description = description(sc, nom_marque, sc['points'])
                photo = photos[rang % len(photos)] if photos else None
                p.image, p.credit = (adresse(photo), credit(photo)) if photo else (None, None)
                p.popularite = random.uniform(0.4, 1.6) / math.sqrt(float(p.ttc))
                p.qualite = random.uniform(3.4, 4.8)
                p.variantes = []
                if p.nom.endswith('Road Pro'):
                    combis = [(t, 'Noir') for t in ['40', '41', '42', '43', '44']] + [('43', 'Blanc'), ('44', 'Blanc')]
                elif p.nom.endswith('Run Light'):
                    combis = [(t, 'Bleu') for t in ['40', '41', '42', '43']]
                else:
                    couleurs = random.sample(sc['couleurs'], min(len(sc['couleurs']),
                                                                 random.choices([1, 2, 3], [5, 4, 2])[0]))
                    combis = [(t, c) for c in couleurs for t in choisir_tailles(sc['tailles'], public)]
                for taille, couleur in combis:
                    id_variante += 1
                    v = {'id': id_variante, 'produit': p, 'taille': taille, 'couleur': couleur}
                    p.variantes.append(v)
                    variantes.append(v)
                produits.append(p)

# Un produit retiré de la vente (il reste en base pour les anciennes commandes) [EF-V-09]
retire = Produit()
id_produit += 1
retire.id, retire.univers, retire.public = id_produit, 'Running', 'Mixte'
retire.sous_categorie = next(s[0] for s in sous_categories_sql if s[2] == 'Vestes et coupe-vent')
retire.nom, retire.marque, retire.ttc = 'Veste coupe-vent de running 2024', marque('Stride'), Decimal('49.90')
retire.ht, retire.achat, retire.actif, retire.age = ht_pour(retire.ttc), Decimal('20.00'), 0, 600
retire.description, retire.image, retire.credit = 'Ancienne collection, retirée du catalogue.', None, None
id_variante += 1
retire.variantes = [{'id': id_variante, 'produit': retire, 'taille': 'M', 'couleur': 'Jaune'}]
produits.append(retire)

FIXES = {p.id for p in produits if p.nom.endswith(('Road Pro', 'Run Light'))}
noms = [p.nom for p in produits]
assert len(noms) == len(set(noms)), 'deux produits ont le même nom'
en_vente = [p for p in produits if p.actif and p.id not in FIXES]

# ============================================================================ stock de départ

stock, seuil, cible = {}, {}, {}
fin_de_serie = {}       # (magasin, variante) -> jour (avant aujourd'hui) où le réassort s'est arrêté
for v in variantes:
    prix = float(v['produit'].ttc)
    for m in MAGASINS:
        if prix < 30:
            q, s = random.randint(3, 10), 3
        elif prix < 100:
            q, s = random.randint(2, 7), 2
        elif prix < 400:
            q, s = random.randint(1, 4), 1
        else:
            q, s = random.randint(1, 2), 1
        if m == 2:
            q = max(1, round(q * 0.8))
        stock[m, v['id']] = q
        seuil[m, v['id']] = s
        cible[m, v['id']] = max(q, s * 3)
        if random.random() < 0.15:
            fin_de_serie[m, v['id']] = random.randint(30, 730)   # plus de réassort depuis : finira en rupture
stock_depart = dict(stock)

# ============================================================================ simulation des ventes

commandes, lignes_commande, mouvements = [], [], []
livraisons = {}           # (magasin, variante) -> jour (en « jours avant aujourd'hui ») de la livraison
id_commande = 0


def poids_univers(univers, mois):
    base = {'Running': 5, 'Fitness': 3, 'Cyclisme': 2.5, 'Randonnée': 2.5, 'Natation': 2,
            'Sports collectifs': 2.5, 'Sports de raquette': 2}[univers]
    if univers in ('Cyclisme', 'Natation') and mois in (5, 6, 7, 8):
        base *= 2.5
    if univers == 'Fitness' and mois in (1, 2, 11, 12):
        base *= 2.5
    if univers in ('Sports collectifs', 'Running') and mois == 9:
        base *= 2
    if univers == 'Randonnée' and mois in (4, 5, 6, 9):
        base *= 2
    if univers == 'Sports de raquette' and mois in (5, 6):
        base *= 1.8
    return base


PAR_UNIVERS = {}
for p in en_vente:
    PAR_UNIVERS.setdefault(p.univers, []).append(p)


def poisson(moyenne):
    seuil_p, k, produit_p = math.exp(-moyenne), 0, random.random()
    while produit_p > seuil_p:
        k += 1
        produit_p *= random.random()
    return k


def choisir_articles(magasin, mois, nb):
    articles = {}
    noms = list(PAR_UNIVERS)
    poids = [poids_univers(u, mois) for u in noms]
    for _ in range(nb):
        for _essai in range(6):
            liste = PAR_UNIVERS[random.choices(noms, poids)[0]]
            p = random.choices(liste, [x.popularite for x in liste])[0]
            dispo = [v for v in p.variantes if stock[magasin, v['id']] > 0 and v['id'] not in articles]
            if dispo:
                v = random.choice(dispo)
                qte = 2 if float(p.ttc) < 15 and random.random() < 0.25 else 1
                articles[v['id']] = (v, min(qte, stock[magasin, v['id']]))
                break
    return list(articles.values())


def vendre(jours, minutes, magasin, client, vendeur, statut, paiement, nb_articles, commentaire):
    global id_commande
    mois = (AUJOURDHUI - datetime.timedelta(days=jours)).month
    articles = choisir_articles(magasin, mois, nb_articles)
    if not articles:
        return None
    id_commande += 1
    date = quand(jours, minutes)
    commandes.append((id_commande, client, vendeur, magasin, date, statut, paiement))
    texte = commentaire.format(n=id_commande)
    for v, qte in articles:
        p = v['produit']
        lignes_commande.append((id_commande, v['id'], qte, p.ht, TVA, p.achat))
        stock[magasin, v['id']] -= qte
        mouvements.append((magasin, v['id'], vendeur, 'VENTE', -qte, date, texte))
        if statut == 'ANNULEE':
            stock[magasin, v['id']] += qte
            mouvements.append((magasin, v['id'], VENDEUR[magasin], 'ANNULATION', qte,
                               quand(max(jours - 1, 0), min(minutes + 60, 1380)),
                               f'Annulation commande n°{id_commande}'))
    return id_commande


# Inventaire d'ouverture : point de départ de l'historique de chaque ligne de stock
for (m, idv), q in sorted(stock_depart.items()):
    mouvements.append((m, idv, VENDEUR[m], 'INVENTAIRE', q, quand(JOURS + 1, 8 * 60),
                       "Inventaire d'ouverture"))

for jours in range(JOURS, -1, -1):
    jour = AUJOURDHUI - datetime.timedelta(days=jours)
    # 1. Livraisons du matin
    for cle, quand_livre in list(livraisons.items()):
        if quand_livre == jours:
            m, idv = cle
            recu = cible[cle] - stock[cle]
            if recu > 0:
                stock[cle] += recu
                mouvements.append((m, idv, VENDEUR[m], 'REASSORT', recu, quand(jours, 8 * 60 + 30),
                                   'Livraison fournisseur'))
            del livraisons[cle]
    # 2. Ventes en caisse
    for m in MAGASINS:
        facteur = {5: 1.8, 6: 1.2 if m == 1 else 0, 0: 0.8}.get(jour.weekday(), 1.0)
        facteur *= 0.9 + 0.1 * (JOURS - jours) / 365   # croissance : 0,9 il y a deux ans, 1,1 aujourd'hui
        for _ in range(poisson(TICKETS_PAR_JOUR[m] * facteur)):
            minutes = random.randint(10 * 60, 19 * 60 + 15)
            client = next((c for c, info in CLIENTS.items() if info['magasin'] == m and jours <= info['inscrit']
                           and random.random() < 0.012), None)
            statut = 'ANNULEE' if random.random() < 0.015 else 'TERMINEE'
            paiement = 'CB' if random.random() < 0.8 else 'ESPECES'
            nb = random.choices([1, 2, 3], [60, 28, 12])[0]
            vendre(jours, minutes, m, client, VENDEUR[m], statut, paiement, nb, 'Commande n°{n}')
        # Commandes à préparer pour un retrait (2 derniers jours) : le vendeur a du travail en arrivant
        if jours <= 2 and not (m == 2 and jour.weekday() == 6):
            vendre(jours, random.randint(9 * 60, 12 * 60), m, None, VENDEUR[m],
                   'PAYEE' if jours == 0 else 'PREPAREE', 'CB', 2, 'Commande n°{n}')
    # 3. Commandes en ligne des deux clients
    for c, info in CLIENTS.items():
        if jours <= info['inscrit'] and (info['inscrit'] - jours) % info['rythme'] == 0:
            if jours == 0:
                statut, paiement = 'EN_ATTENTE', None          # réservée, à payer au magasin
            elif jours <= 1:
                statut, paiement = 'PAYEE', 'CB'
            elif jours <= 4:
                statut, paiement = 'PREPAREE', 'CB'
            else:
                statut, paiement = ('ANNULEE' if random.random() < 0.05 else 'TERMINEE'), 'CB'
            vendre(jours, random.randint(8 * 60, 22 * 60), info['magasin'], c, None, statut, paiement,
                   random.choice([1, 2, 2, 3]), 'Commande n°{n} en ligne')
    # 4. Fin de journée : on commande ce qui passe sous le seuil (livré 5 à 20 jours plus tard)
    for cle, q in stock.items():
        if q <= seuil[cle] and cle not in livraisons and jours > fin_de_serie.get(cle, 0):
            livraisons[cle] = max(0, jours - random.randint(5, 20))

# ============================================================================ produits fixes des tests

# Road Pro 42 Noir : 8 à Paris, 4 à Lyon. Run Light 42 Bleu : rupture partout ; 41 Bleu : 6 à Paris seulement.
for p in produits:
    if p.id in FIXES:
        for v in p.variantes:
            for m in MAGASINS:
                q = 6 if m == 1 else 3
                if p.nom.endswith('Road Pro') and v['taille'] == '42':
                    q = 8 if m == 1 else 4
                if p.nom.endswith('Run Light') and v['taille'] == '42':
                    q = 0
                if p.nom.endswith('Run Light') and v['taille'] == '41':
                    q = 6 if m == 1 else 0
                mouvements.append((m, v['id'], VENDEUR[m], 'INVENTAIRE', q - stock[m, v['id']],
                                   quand(30, 9 * 60), 'Inventaire tournant'))
                stock[m, v['id']] = q
                seuil[m, v['id']] = 3

assert all(q >= 0 for q in stock.values())

# ============================================================================ avis

PRENOMS = ['Thomas', 'Inès', 'Lucas', 'Chloé', 'Nathan', 'Manon', 'Yanis', 'Sarah', 'Hugo', 'Camille', 'Jules',
           'Emma', 'Adam', 'Léna', 'Rayan', 'Zoé', 'Mehdi', 'Julie', 'Louis', 'Clara', 'Karim', 'Anaïs', 'Théo',
           'Lina', 'Maxime', 'Nora', 'Paul', 'Alice', 'Bilal', 'Margaux']
BONS = ['Excellent rapport qualité-prix.', 'Je recommande, conforme à la description.',
        'Très satisfait, rien à redire.', 'Solide et bien fini.', 'Top pour débuter !',
        'Deuxième achat, toujours aussi content.', 'Le vendeur m\'a bien conseillé, produit parfait.']
MOYENS = ['Correct pour le prix, sans plus.', 'Bon produit mais la couleur est un peu différente de la photo.',
          'Fait le travail, finitions moyennes.']
MAUVAIS = ['Déçu, s\'use trop vite.', 'Pas à la hauteur de mes attentes.', 'Retourné, ne me convenait pas.']
PAR_FAMILLE = {
    'chaussure': ['Bon amorti, aucune ampoule après 20 km.', 'Taille normalement, très confortables.',
                  'Accroche impeccable sur sol mouillé.', 'Taille un peu petit, prendre une pointure au-dessus.'],
    'textile': ['Sèche très vite, idéal pour l\'été.', 'Coupe agréable, tissu doux.',
                'Taille un peu grand, prendre une taille en dessous.'],
    'velo': ['Vélo fluide, réglages faciles.', 'Montage simple, roule très bien.', 'Freinage efficace, je suis ravi.'],
    'ballon': ['Bon rebond, tient bien en main.', 'Résiste bien sur synthétique.'],
}


def famille(p):
    if 'Chaussures' in p.sc['base'] or 'Sandales' in p.sc['base']:
        return 'chaussure'
    if p.sc['tailles'] in ('vetements', 'enfant'):
        return 'textile'
    if p.sc['tailles'] in ('cadre', 'cadre_enfant'):
        return 'velo'
    if p.sc['tailles'].startswith('ballon'):
        return 'ballon'
    return None


avis = []
for p in en_vente:
    for _ in range(min(25, int(random.expovariate(1 / 6) * p.popularite * 8))):
        note = max(1, min(5, round(random.gauss(p.qualite, 0.8))))
        commentaire = None
        if random.random() < 0.7:
            propres = PAR_FAMILLE.get(famille(p), [])
            choix = (BONS + propres) if note >= 4 else (MOYENS + propres[-1:]) if note == 3 else MAUVAIS
            commentaire = random.choice(choix)
        pseudo = f'{random.choice(PRENOMS)} {random.choice("ABCDEFGHJLMNPRST")}.'
        jours = random.randint(5, 700)
        avis.append((p.id, None, pseudo, note, commentaire, quand(jours, random.randint(8 * 60, 22 * 60))))

# Les deux clients notent quelques produits qu'ils ont achetés
achats = {}
for (idc, client, _v, _m, _d, statut, _p) in commandes:
    if client and statut != 'ANNULEE':
        achats.setdefault(client, set()).add(idc)
produit_de = {v['id']: v['produit'] for v in variantes}
avis_clients = []
for client, ids in achats.items():
    deja = set()
    for (idc, idv, *_r) in lignes_commande:
        p = produit_de[idv]
        if idc in ids and p.id not in deja and len(deja) < (3 if client == 4 else 1):
            deja.add(p.id)
            avis_clients.append((p.id, client, CLIENTS[client]['pseudo'], random.choice([4, 5, 5]),
                                 random.choice(BONS), quand(random.randint(1, 20), 20 * 60)))

# ============================================================================ envies et paniers

favoris, paniers = [], []
for client, info in CLIENTS.items():
    m = info['magasin']
    for p in random.sample(en_vente, 4 if client == 4 else 2):
        favoris.append((client, p.id, quand(random.randint(1, 60), 21 * 60)))
    pris = 0
    for p in random.sample(en_vente, 30):
        v = next((v for v in p.variantes if stock[m, v['id']] > 2), None)
        if v and pris < (2 if client == 4 else 1):
            paniers.append((client, v['id'], 1))
            pris += 1

# ============================================================================ écriture des fichiers

ENTETE = """-- =============================================================================
--  SPORTEO - {titre}
--  FICHIER GÉNÉRÉ par outils/generer_donnees.py : modifier le script Python, pas ce fichier.
{lignes}
-- =============================================================================

USE sporteo;

"""

nb_variantes = len(variantes) + 1
catalogue = ENTETE.format(titre='Script 3/4 : le catalogue', lignes='\n'.join([
    '--  À exécuter APRÈS sporteo_mlr1.sql et comptes.sql.',
    f'--  {len(univers_sql)} univers, {len(categories_sql)} catégories, {len(sous_categories_sql)} sous-catégories,',
    f'--  {len(produits)} produits, {nb_variantes} variantes, stock dans les {len(MAGASINS)} magasins, {len(avis)} avis.',
    '--  Prix : HT + taux de TVA ; le TTC est calculé par MySQL (colonne PRIX_VENTE_TTC).',
    '--  Photos : Wikimedia Commons, licences libres. L\'auteur et la licence sont dans CREDIT_IMAGE',
    '--  et s\'affichent sous chaque photo dans l\'appli.',
]))
catalogue += inserts('UNIVERS', ['ID_UNIVERS', 'NOM_UNIVERS', 'IMAGE_UNIVERS', 'CREDIT_IMAGE_UNIVERS'], univers_sql)
catalogue += '\n' + inserts('CATEGORIE', ['ID_CATEGORIE', 'ID_UNIVERS', 'NOM_CATEGORIE'], categories_sql)
catalogue += '\n' + inserts('SOUS_CATEGORIE', ['ID_SOUS_CATEGORIE', 'ID_CATEGORIE', 'NOM_SOUS_CATEGORIE'],
                            sous_categories_sql)
catalogue += '\n' + inserts('MARQUE', ['ID_MARQUE', 'NOM_MARQUE'], [(i, n) for n, i in marques.items()])
catalogue += '\n' + inserts('PRODUIT', ['ID_PRODUIT', 'ID_SOUS_CATEGORIE', 'ID_MARQUE', 'NOM_PRODUIT', 'DESC_PRODUIT',
                                        'PUBLIC_PRODUIT', 'PRIX_VENTE_HT', 'TAUX_TVA', 'PRIX_ACHAT_HT',
                                        'IMAGE_PRODUIT', 'CREDIT_IMAGE', 'DATE_AJOUT', 'ACTIF_PRODUIT'],
                            [(p.id, p.sous_categorie, p.marque, p.nom, p.description, p.public, p.ht, TVA, p.achat,
                              p.image, p.credit, Brut(f'CURDATE() - INTERVAL {p.age} DAY'), p.actif)
                             for p in produits])
toutes_variantes = variantes + retire.variantes
catalogue += '\n' + inserts('VARIANT', ['ID_VARIANT', 'ID_PRODUIT', 'TAILLE', 'COULEUR'],
                            [(v['id'], v['produit'].id, v['taille'], v['couleur']) for v in toutes_variantes])
catalogue += '\n' + inserts('STOCK', ['ID_MAGASIN', 'ID_VARIANT', 'QUANTITE', 'SEUIL_ALERTE'],
                            [(m, idv, q, seuil[m, idv]) for (m, idv), q in sorted(stock.items())])
catalogue += '\n' + inserts('AVIS', ['ID_PRODUIT', 'ID_UTILISATEUR', 'PSEUDO_AVIS', 'NOTE_AVIS', 'COMMENTAIRE_AVIS',
                                     'DATE_AVIS'], avis)

annulees = {c[0] for c in commandes if c[5] in ('ANNULEE', 'EN_ATTENTE')}
ca_ht = sum(l[2] * l[3] for l in lignes_commande if l[0] not in annulees)
historique = ENTETE.format(titre='Script 4/4 : un an de ventes', lignes='\n'.join([
    '--  À exécuter APRÈS catalogue.sql.',
    f'--  {len(commandes)} commandes ({len(lignes_commande)} lignes), {len(mouvements)} mouvements de stock.',
    '--  Ventes en caisse des 2 vendeurs, commandes en ligne des 2 clients, réassorts, annulations.',
    '--  La somme des mouvements de chaque ligne de stock redonne la quantité de catalogue.sql.',
]))
historique += inserts('COMMANDE', ['ID_COMMANDE', 'ID_CLIENT', 'ID_VENDEUR', 'ID_MAGASIN', 'DATE_COMMANDE', 'STATUT',
                                   'MODE_PAIEMENT'], commandes)
historique += '\n' + inserts('LIGNE_COMMANDE', ['ID_COMMANDE', 'ID_VARIANT', 'QUANTITE', 'PRIX_UNITAIRE_HT', 'TAUX_TVA',
                                                'PRIX_ACHAT_UNITAIRE'], lignes_commande)
historique += '\n' + inserts('MOUVEMENT_STOCK', ['ID_MAGASIN', 'ID_VARIANT', 'ID_EMPLOYE', 'TYPE_MOUVEMENT',
                                                 'QUANTITE_MOUVEMENT', 'DATE_MOUVEMENT', 'COMMENTAIRE'], mouvements)
historique += '\n' + inserts('AVIS', ['ID_PRODUIT', 'ID_UTILISATEUR', 'PSEUDO_AVIS', 'NOTE_AVIS', 'COMMENTAIRE_AVIS',
                                      'DATE_AVIS'], avis_clients)
historique += '\n' + inserts('FAVORI', ['ID_UTILISATEUR', 'ID_PRODUIT', 'DATE_AJOUT'], favoris)
historique += '\n' + inserts('LIGNE_PANIER', ['ID_UTILISATEUR', 'ID_VARIANT', 'QUANTITE'], paniers)

for nom, contenu in (('catalogue.sql', catalogue), ('historique_ventes.sql', historique)):
    with open(os.path.join(BDD, nom), 'w', encoding='utf-8', newline='\n') as f:
        f.write(contenu)

# Contrôle : la somme des mouvements redonne bien le stock final
somme = {}
for (m, idv, _e, _t, q, _d, _c) in mouvements:
    somme[m, idv] = somme.get((m, idv), 0) + q
assert all(somme.get(cle, 0) == q for cle, q in stock.items()), 'mouvements et stock en désaccord'

ruptures = sum(1 for q in stock.values() if q == 0)
tension = sum(1 for cle, q in stock.items() if q <= seuil[cle])
print(f'{len(produits)} produits, {nb_variantes} variantes, {len(stock)} lignes de stock '
      f'({tension} en tension dont {ruptures} en rupture)')
print(f'{len(commandes)} commandes, {len(lignes_commande)} lignes, {len(mouvements)} mouvements, '
      f'{len(avis) + len(avis_clients)} avis, CA HT {ca_ht:.0f} €')
print('sans photo :', sum(1 for p in produits if p.actif and not p.image))
