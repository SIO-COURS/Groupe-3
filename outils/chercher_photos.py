# -*- coding: utf-8 -*-
"""
Cherche des photos LIBRES DE DROITS sur Wikimedia Commons pour chaque rayon du catalogue (taxonomie.py)
et les range dans outils/photos_commons.json, avec l'auteur et la licence de chaque photo.

À lancer une seule fois (le fichier JSON est versionné) :  python outils/chercher_photos.py
generer_donnees.py lit ensuite ce JSON : la génération du SQL ne dépend plus d'Internet.

Les photos ne sont pas copiées : la base garde leur adresse (IMAGE_PRODUIT) et l'appli les télécharge.
Wikimedia Commons n'héberge que des fichiers sous licence libre (CC BY, CC BY-SA, domaine public…) :
l'appli affiche l'auteur et la licence sous chaque photo, comme ces licences le demandent.

Tri des photos : le titre du fichier doit NOMMER l'objet du rayon (MOTS ci-dessous) et ne contenir
aucun mot de la liste INTERDITS (militaire, archives anciennes, sous-vêtements…).
Les réponses brutes de Commons sont gardées dans outils/.cache_commons.json pour ne pas
réinterroger le site quand on ajuste le tri.
"""
import html
import json
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.dirname(__file__))
from taxonomie import UNIVERS  # noqa: E402

API = 'https://commons.wikimedia.org/w/api.php'
AGENT = 'SporteoCatalogue/1.0 (projet etudiant BTS SIO, usage pedagogique)'
ICI = os.path.dirname(os.path.abspath(__file__))
SORTIE = os.path.join(ICI, 'photos_commons.json')
CACHE = os.path.join(ICI, '.cache_commons.json')
PAR_RAYON = 8          # photos gardées par sous-catégorie
LARGEUR_MIN = 960      # l'appli affiche la fiche produit en 960 px de large

INTERDITS = re.compile(
    r'logo|map\b|diagram|icon|svg|drawing|illustration|poster|stamp|coat of arms|flag|chart|sketch|painting|'
    r'cartoon|clipart|screenshot|patent|advert|catalog|museum|statue|banknote|coin\b|book|magazine|newspaper|'
    r'texture|fabric|swatch|'
    r'label|graffiti|mural|ticket|soldier|military|army|navy|marine|war\b|gun|rifle|weapon|police|protest|riot|'
    r'jockstrap|underwear|lingerie|nude|naked|topless|corpse|funeral|accident|crash|injur|blood|prison|church|'
    r'temple|mosque|meme|pixel art|fortepan|forgotten|abandoned|\(AM |archive|vintage|antique|historic|'
    r'president|minister|politic|election|parade|demonstration|refugee|bikini|sexy|fetish|tattoo|cigarette|'
    r'beer|alcohol|\b1[89]\d\d\b', re.I)

# Le titre doit contenir l'un de ces mots (anglais, allemand ou français)
MOTS = {
    'Chaussures route': r'shoe|sneaker|trainer|laufschuh',
    'Chaussures trail': r'shoe|trail',
    'Chaussures enfant': r'shoe|sneaker',
    'T-shirts': r'shirt|tee\b|jersey',
    'Shorts': r'shorts',
    'Collants et leggings': r'tights|legging',
    'Vestes et coupe-vent': r'jacket|windbreaker|anorak|windjacke',
    'Montres GPS': r'watch|uhr\b|forerunner|fenix|polar',
    'Ceintures et porte-gourdes': r'waist ?(bag|pack)|fanny ?pack|bum ?bag|hip ?bag|running belt|hydration (belt|pack|vest)',
    'Chaussettes': r'sock',
    'Casquettes et bandeaux': r'\bcap\b|headband|visor|baseball cap',
    'Haltères': r'dumbbell|hantel',
    'Kettlebells': r'kettlebell',
    'Barres et disques': r'plate|barbell',
    'Bancs de musculation': r'bench',
    "Vélos d'appartement": r'exercise bike|stationary|spinning|ergometer|indoor (bike|cycl)',
    'Tapis de course': r'treadmill',
    'Rameurs': r'rower|rowing machine|ergometer|concept ?2',
    'Cordes à sauter': r'rope',
    'Tapis de yoga': r'mat\b|mats\b',
    'Briques et sangles': r'block|strap',
    'Swiss balls': r'ball',
    'Leggings': r'legging|yoga pants',
    'Brassières': r'\bbra\b|sports bra',
    'Débardeurs et t-shirts': r'tank top|singlet|shirt',
    'Vélos de route': r'bicycle|bike|cycle|rennrad',
    'VTT': r'mountain ?bike|mtb|bike',
    'Vélos de ville': r'bicycle|bike|fiets|cycle',
    'Vélos électriques': r'electric|e-?bike|pedelec',
    'Vélos enfant': r'bicycle|bike|balance',
    'Casques route': r'helmet',
    'Casques VTT': r'helmet',
    'Casques urbains': r'helmet',
    'Maillots vélo': r'jersey',
    'Cuissards': r'shorts|bib',
    'Gants vélo': r'glove',
    'Lunettes vélo': r'glasses|eyewear|goggles',
    'Éclairages': r'light|lamp',
    'Antivols': r'lock',
    'Pompes': r'pump',
    'Bidons': r'bottle',
    'Chaussures montagne': r'boot|shoe',
    'Sandales de marche': r'sandal',
    'Sacs de randonnée': r'backpack|rucksack|daypack',
    'Sacs de trek': r'backpack|rucksack',
    'Vestes imperméables': r'jacket|raincoat|anorak|hardshell',
    'Polaires': r'fleece|polar jacket',
    'Pantalons': r'pants|trousers',
    'Tentes': r'tent\b|tents\b|zelt',
    'Sacs de couchage': r'sleeping bag',
    'Matelas': r'pad\b|mattress|mat\b',
    'Réchauds': r'stove',
    'Bâtons': r'pole|stick',
    'Gourdes': r'bottle|flask|canteen',
    'Lampes frontales': r'headlamp|head ?torch|head lamp|stirnlampe',
    'Maillots femme': r'swimsuit|swimwear|bathing suit|maillot',
    'Maillots homme': r'trunks|briefs|swimwear|jammer|swim ?suit',
    'Maillots enfant': r'swim|bathing',
    'Lunettes de natation': r'goggles',
    'Bonnets': r'\bcap\b|caps\b',
    'Palmes': r'swim ?fins|flippers|diving fins|swimming fins|palmes',
    'Planches et pull-buoys': r'kickboard|buoy|board',
    'Serviettes microfibre': r'towel',
    'Ballons de football': r'ball',
    'Chaussures de football': r'boot|cleat|shoe',
    'Protège-tibias': r'shin|guard',
    'Maillots de football': r'jersey|shirt|kit\b',
    'Ballons de basket': r'basketball|ball',
    'Paniers de basket': r'hoop|basket|backboard',
    'Chaussures de basket': r'shoe|sneaker',
    'Ballons de rugby': r'ball',
    'Ballons de volley': r'ball',
    'Ballons de handball': r'ball',
    'Raquettes de tennis': r'racket|racquet',
    'Balles de tennis': r'ball',
    'Sacs de tennis': r'bag',
    'Chaussures de tennis': r'shoe|sneaker',
    'Raquettes de badminton': r'racket|racquet',
    'Volants': r'shuttlecock|shuttle',
    'Raquettes de padel': r'padel|paddle|racket',
    'Balles de padel': r'ball',
    'Raquettes de ping-pong': r'racket|\bbat\b|paddle',
    'Balles de ping-pong': r'ball',
    'Tables de ping-pong': r'table',
}
MOTS_UNIVERS = {
    'Running': r'running|marathon|runner|race',
    'Fitness': r'fitness|gym|workout',
    'Cyclisme': r'cycling|bicycle|cyclist|bike',
    'Randonnée': r'hiking|hiker|trail|trek',
    'Natation': r'swimming|swimmer|pool',
    'Sports collectifs': r'football|soccer|match',
    'Sports de raquette': r'tennis',
}


def appeler(params):
    """Appel poli : on attend si Commons demande de ralentir (erreur 429)."""
    url = API + '?' + urllib.parse.urlencode(params)
    requete = urllib.request.Request(url, headers={'User-Agent': AGENT})
    for essai in range(6):
        try:
            with urllib.request.urlopen(requete, timeout=30) as reponse:
                return json.load(reponse)
        except urllib.error.HTTPError as e:
            if e.code != 429:
                raise
            attente = int(e.headers.get('Retry-After') or 20) + 10 * essai
            print('  Commons demande de ralentir : pause de', attente, 's', flush=True)
            time.sleep(attente)
    raise RuntimeError('Commons refuse les requêtes : réessayer plus tard')


def texte(valeur):
    """Champ HTML de Commons (auteur…) -> texte court."""
    sans_balises = re.sub(r'<[^>]+>', '', html.unescape(valeur or ''))
    return re.sub(r'\s+', ' ', sans_balises).strip()[:80]


def chercher(recherche, cache, combien=50):
    """Photos candidates (format, taille et licence corrects), depuis le cache si possible."""
    cle = f'{recherche}|{combien}'
    if cle not in cache:
        donnees = appeler({
            'action': 'query', 'format': 'json', 'generator': 'search', 'gsrnamespace': 6,
            'gsrsearch': recherche + ' filetype:bitmap', 'gsrlimit': combien,
            'prop': 'imageinfo', 'iiprop': 'url|size|mime|extmetadata', 'iiurlwidth': 500,
            'iiextmetadatafilter': 'Artist|LicenseShortName',
        })
        pages = sorted(donnees.get('query', {}).get('pages', {}).values(), key=lambda p: p.get('index', 0))
        photos = []
        for page in pages:
            info = (page.get('imageinfo') or [{}])[0]
            largeur, hauteur = info.get('width', 0), info.get('height', 0)
            miniature = info.get('thumburl', '')
            meta = info.get('extmetadata', {})
            licence = texte(meta.get('LicenseShortName', {}).get('value'))
            if (info.get('mime') not in ('image/jpeg', 'image/png') or largeur < LARGEUR_MIN or hauteur < 400
                    or not 0.6 <= largeur / hauteur <= 1.9 or '/500px-' not in miniature or not licence):
                continue
            photos.append({'url': miniature, 'titre': page['title'][len('File:'):],
                           'auteur': texte(meta.get('Artist', {}).get('value')) or 'auteur inconnu',
                           'licence': licence, 'page': info.get('descriptionurl', '')})
        cache[cle] = photos
        with open(CACHE, 'w', encoding='utf-8') as f:
            json.dump(cache, f, ensure_ascii=False)
        time.sleep(1.5)
    return cache[cle]


# Photos écartées à la main après relecture (outils/photos_ecartees.txt : un titre par ligne)
with open(os.path.join(ICI, 'photos_ecartees.txt'), encoding='utf-8') as _f:
    ECARTEES = {ligne.strip() for ligne in _f if ligne.strip() and not ligne.startswith('#')}


def garder(photo, mots, deja):
    titre = photo['titre']
    return (photo['url'] not in deja and titre not in ECARTEES and not INTERDITS.search(titre)
            and re.search(mots, titre, re.I))


def main():
    cache = {}
    if os.path.exists(CACHE):
        with open(CACHE, encoding='utf-8') as f:
            cache = json.load(f)
    resultat = {'univers': {}, 'rayons': {}}
    deja = set()   # une photo ne sert qu'une fois dans tout le catalogue
    for nom_univers, recherche_univers, categories in UNIVERS:
        for photo in chercher(recherche_univers, cache):
            if garder(photo, MOTS_UNIVERS[nom_univers], deja):
                resultat['univers'][nom_univers] = photo
                deja.add(photo['url'])
                break
        for nom_categorie, sous_categories in categories:
            for sc in sous_categories:
                gardees = []
                for recherche in sc['photos']:
                    for photo in chercher(recherche, cache):
                        if len(gardees) < PAR_RAYON and garder(photo, MOTS[sc['nom']], deja):
                            gardees.append(photo)
                            deja.add(photo['url'])
                resultat['rayons'][nom_univers + ' / ' + sc['nom']] = gardees
                print(f'{len(gardees):2d}  {nom_univers} / {sc["nom"]}', flush=True)
    with open(SORTIE, 'w', encoding='utf-8') as f:
        json.dump(resultat, f, ensure_ascii=False, indent=1)
    print('->', SORTIE)


if __name__ == '__main__':
    main()
