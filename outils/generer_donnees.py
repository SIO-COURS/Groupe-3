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
Les produits viennent de outils/produits_reels.py (vrais produits, photo officielle de la marque).
"""
import datetime
import math
import os
import random
import sys
from decimal import Decimal, ROUND_HALF_UP

sys.path.insert(0, os.path.dirname(__file__))
from taxonomie import UNIVERS, TAILLES  # noqa: E402
from produits_reels import PRODUITS  # noqa: E402

random.seed(2026)
ICI = os.path.dirname(os.path.abspath(__file__))
BDD = os.path.join(ICI, '..', 'app', 'Script bdd')

TVA = Decimal('20.00')
JOURS = 730                                  # deux ans : « cette année » contre « l'an dernier à date »
# Jour de référence de la simulation (saisons, jours de la semaine). Fixe : le script redonne toujours
# les mêmes fichiers. Les dates écrites en base restent relatives au jour de l'import (CURDATE()).
AUJOURDHUI = datetime.date(2026, 12, 3)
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
    """Le prix HT, à 4 décimales comme en base, qui redonne exactement ce prix TTC (159,99 € -> 133,3250 € HT)."""
    ht = (ttc / (1 + TVA / 100)).quantize(Decimal('0.0001'), ROUND_HALF_UP)
    assert ttc_de(ht) == ttc
    return ht


# ============================================================================ catalogue

class Produit:
    pass


univers_sql, categories_sql, sous_categories_sql, marques, produits, variantes = [], [], [], {}, [], []


def marque(nom):
    if nom not in marques:
        marques[nom] = len(marques) + 1
    return marques[nom]


NIKE_FOND = 'u_9ddf04c7-2a9a-4d76-add1-d15af8f0263d,c_scale,fl_relative,w_1.0,h_1.0,fl_layer_apply'
SOURCES = {   # préfixe de la référence -> (adresse de la miniature 500 px, site d'origine)
    'dk': ('https://contents.mediadecathlon.com/{}/picture.jpg?format=jpg&f=500x500', 'decathlon.fr'),
    'is': ('https://media.intersport.fr/is/image/intersportfr/{}?wid=500&hei=500&fmt=jpg', 'intersport.fr'),
    'nk': ('https://static.nike.com/a/images/c_limit,w_500,f_auto/t_product_v1/' + NIKE_FOND + '/{}', 'nike.com'),
    'ar': ('https://www.arenasport.com/media/catalog/product/cache/{}', 'arenasport.com'),
    'gr': ('https://vault.widen.net/content/{}?w=500&h=500', 'giro.com'),
}


def photo(ref, nom_marque):
    """L'adresse de la photo officielle du produit et son crédit : la photo appartient à la marque."""
    source, code = ref.split(':', 1)
    modele, site = SOURCES[source]
    url = modele.format(code)
    assert len(url) <= 500, url
    return url, f'© {nom_marque} · photo officielle · {site}'


def prix_ttc(texte):
    """« 129,99 » -> Decimal('129.99'), le prix TTC affiché sur le site d'origine."""
    return Decimal(texte.replace(',', '.'))


def cle_tailles(cle, public):
    """Les enfants ont leurs propres pointures et tailles."""
    if public == 'Enfant':
        return {'pointures': 'pointures_enfant', 'vetements': 'enfant', 'cadre': 'cadre_enfant'}.get(cle, cle)
    return cle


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


# Les 2 premiers produits (Chaussures route) servent aux tests automatiques et aux démos de la documentation :
#   n° 1 Nike Pegasus 42 : 40 à 44 en Noir, 43 et 44 en Blanc ; n° 2 Asics Gel-Nimbus 28 : 40 à 43 en Bleu.
FIXES = {1, 2}

id_produit = 0
id_variante = 0
id_categorie = 0
id_sous_categorie = 0
for id_univers, (nom_univers, categories) in enumerate(UNIVERS, start=1):
    photo_univers = None
    for nom_categorie, sous_categories in categories:
        id_categorie += 1
        categories_sql.append((id_categorie, id_univers, nom_categorie))
        for sc in sous_categories:
            id_sous_categorie += 1
            sous_categories_sql.append((id_sous_categorie, id_categorie, sc['nom']))
            assert PRODUITS.get(sc['nom']), 'aucun produit pour ' + sc['nom']
            for entree in PRODUITS[sc['nom']]:
                nom_marque, nom, texte_prix, note, nb_avis, ref, public, couleur = entree[:8]
                tailles = entree[8] if len(entree) > 8 else sc['tailles']   # une taille propre au produit
                id_produit += 1
                p = Produit()
                p.id, p.univers, p.sous_categorie, p.sc = id_produit, nom_univers, id_sous_categorie, sc
                p.nom, p.public, p.actif = nom, public, 1
                p.ttc = prix_ttc(texte_prix)
                p.marque = marque(nom_marque)
                p.ht = ht_pour(p.ttc)
                p.achat = (p.ht * Decimal(random.uniform(0.42, 0.6))).quantize(Decimal('0.01'))
                p.description = description(sc, nom_marque, sc['points'])
                p.image, p.credit = photo(ref, nom_marque)
                photo_univers = photo_univers or (p.image, p.credit)   # le 1er produit représente son sport
                p.age = 400 if p.id in FIXES else random.randint(0, 420)
                # Le nombre d'avis et la note du site d'origine guident la popularité et les notes simulées
                p.popularite = math.log(10 + nb_avis) * random.uniform(0.6, 1.4) / math.sqrt(float(p.ttc))
                p.qualite = note or random.uniform(3.8, 4.6)
                p.variantes = []
                if p.id == 1:
                    combis = [(t, 'Noir') for t in ['40', '41', '42', '43', '44']] + [('43', 'Blanc'), ('44', 'Blanc')]
                elif p.id == 2:
                    combis = [(t, 'Bleu') for t in ['40', '41', '42', '43']]
                else:
                    cle = cle_tailles(tailles, public)
                    combis = [(t, couleur) for t in choisir_tailles(cle, public)]
                for taille, c in combis:
                    id_variante += 1
                    v = {'id': id_variante, 'produit': p, 'taille': taille, 'couleur': c}
                    p.variantes.append(v)
                    variantes.append(v)
                produits.append(p)
    univers_sql.append((id_univers, nom_univers) + (photo_univers or (None, None)))

# Un produit retiré de la vente (il reste en base pour les anciennes commandes) [EF-V-09]
retire = Produit()
id_produit += 1
retire.id, retire.univers, retire.public = id_produit, 'Running', 'Mixte'
retire.sous_categorie = next(s[0] for s in sous_categories_sql if s[2] == 'Vestes et coupe-vent')
retire.nom, retire.marque, retire.ttc = 'Veste coupe-vent de running 2024', marque('Kiprun'), Decimal('49.90')
retire.ht, retire.achat, retire.actif, retire.age = ht_pour(retire.ttc), Decimal('20.00'), 0, 600
retire.description, retire.image, retire.credit = 'Ancienne collection, retirée du catalogue.', None, None
id_variante += 1
retire.variantes = [{'id': id_variante, 'produit': retire, 'taille': 'M', 'couleur': 'Jaune'}]
produits.append(retire)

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
        # Pas d'effet « jour de la semaine » ici : le jour réel n'est connu qu'à l'import (voir FERMETURES).
        facteur = 0.9 + 0.1 * (JOURS - jours) / 365   # croissance : 0,9 il y a deux ans, 1,1 aujourd'hui
        for _ in range(poisson(TICKETS_PAR_JOUR[m] * facteur)):
            minutes = random.randint(10 * 60, 19 * 60 + 15)
            client = next((c for c, info in CLIENTS.items() if info['magasin'] == m and jours <= info['inscrit']
                           and random.random() < 0.012), None)
            statut = 'ANNULEE' if random.random() < 0.015 else 'TERMINEE'
            paiement = 'CB' if random.random() < 0.8 else 'ESPECES'
            nb = random.choices([1, 2, 3], [60, 28, 12])[0]
            vendre(jours, minutes, m, client, VENDEUR[m], statut, paiement, nb, 'Commande n°{n}')
        # Commandes à préparer pour un retrait (2 derniers jours) : le vendeur a du travail en arrivant
        if jours <= 2:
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

# Pegasus 42 en 42 Noir : 8 à Paris, 4 à Lyon. Gel-Nimbus 28 en 42 Bleu : rupture partout ; 41 Bleu : 6 à Paris seulement.
for p in produits:
    if p.id in FIXES:
        for v in p.variantes:
            for m in MAGASINS:
                q = 6 if m == 1 else 3
                if p.id == 1 and v['taille'] == '42':
                    q = 8 if m == 1 else 4
                if p.id == 2 and v['taille'] == '42':
                    q = 0
                if p.id == 2 and v['taille'] == '41':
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
# Phrases propres à une famille de produits. Les deux familles de chaussures ont le même nombre de phrases :
# le tirage au sort reste identique, seuls les mots changent.
PAR_FAMILLE = {
    'chaussure_course': ['Bon amorti, aucune ampoule après 20 km.', 'Taille normalement, très confortables.',
                         'Accroche impeccable sur sol mouillé.', 'Taille un peu petit, prendre une pointure au-dessus.'],
    'chaussure_terrain': ['Bon maintien de la cheville sur les appuis.', 'Taille normalement, très confortables.',
                          'Accroche impeccable sur le terrain.', 'Taille un peu petit, prendre une pointure au-dessus.'],
    'textile': ['Sèche très vite, idéal pour l\'été.', 'Coupe agréable, tissu doux.',
                'Taille un peu grand, prendre une taille en dessous.'],
    'velo': ['Vélo fluide, réglages faciles.', 'Montage simple, roule très bien.', 'Freinage efficace, je suis ravi.'],
    'ballon': ['Bon rebond, tient bien en main.', 'Résiste bien sur synthétique.'],
}


def famille(p):
    """La famille du produit, pour choisir des commentaires qui lui vont (None : commentaires généraux)."""
    if p.sc['base'] in ('Chaussures de football', 'Chaussures de basket', 'Chaussures de tennis'):
        return 'chaussure_terrain'
    if 'Chaussures' in p.sc['base'] or 'Sandales' in p.sc['base']:
        return 'chaussure_course'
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
    '--  Vrais produits, avec la photo officielle publiée par la marque (nike.com, decathlon.fr,',
    '--  intersport.fr) : seule l\'adresse est enregistrée, le crédit est dans CREDIT_IMAGE.',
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
lignes_stock = [(m, idv, q, seuil[m, idv]) for (m, idv), q in sorted(stock.items())]
# Le produit retiré garde une ligne de stock à 0 dans chaque magasin : remis en vente, il peut être réassorti.
lignes_stock += [(m, v['id'], 0, 2) for v in retire.variantes for m in MAGASINS]
catalogue += '\n' + inserts('STOCK', ['ID_MAGASIN', 'ID_VARIANT', 'QUANTITE', 'SEUIL_ALERTE'], lignes_stock)
catalogue += '\n' + inserts('AVIS', ['ID_PRODUIT', 'ID_UTILISATEUR', 'PSEUDO_AVIS', 'NOTE_AVIS', 'COMMENTAIRE_AVIS',
                                     'DATE_AVIS'], avis)

annulees = {c[0] for c in commandes if c[5] in ('ANNULEE', 'EN_ATTENTE')}
ca_ht = sum(l[2] * l[3] for l in lignes_commande if l[0] not in annulees)
historique = ENTETE.format(titre='Script 4/4 : deux ans de ventes', lignes='\n'.join([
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

# Les dates sont relatives au jour de l'import : le jour de la semaine n'est connu qu'à ce moment-là.
# Lyon est fermé le dimanche : ce qui s'y passe en magasin un dimanche (ventes en caisse, livraisons,
# gestes des vendeurs) est avancé au samedi. Les quantités ne changent pas : le stock reste égal
# à la somme des mouvements. Les commandes en ligne, elles, peuvent tomber un dimanche.
FERMETURES = '''
-- Lyon est fermé le dimanche (horaires du magasin) : l'activité en magasin du dimanche passe au samedi.
UPDATE COMMANDE SET DATE_COMMANDE = DATE_COMMANDE - INTERVAL 1 DAY
 WHERE ID_MAGASIN = 2 AND ID_VENDEUR IS NOT NULL AND DAYOFWEEK(DATE_COMMANDE) = 1;
UPDATE MOUVEMENT_STOCK SET DATE_MOUVEMENT = DATE_MOUVEMENT - INTERVAL 1 DAY
 WHERE ID_MAGASIN = 2 AND ID_EMPLOYE IS NOT NULL AND DAYOFWEEK(DATE_MOUVEMENT) = 1;
'''
historique += FERMETURES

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
