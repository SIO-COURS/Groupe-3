# -*- coding: utf-8 -*-
"""
L'arbre du catalogue Sporteo : univers -> catégories -> sous-catégories. Lu par generer_donnees.py.
Les produits eux-mêmes (vrais modèles, prix, photo officielle) sont dans produits_reels.py.

Chaque sous-catégorie :
  nom       : nom affiché
  base      : ce qu'est le produit, repris dans sa description (« Casque vélo route signé Giro… »)
  tailles   : clé de TAILLES (les variantes de chaque produit)
  public    : publics possibles (Homme, Femme, Enfant, Mixte)
  points    : arguments repris dans la description
"""

TAILLES = {
    'pointures': ['38', '39', '40', '41', '42', '43', '44', '45', '46'],
    'pointures_enfant': ['28', '30', '32', '34', '36'],
    'vetements': ['XS', 'S', 'M', 'L', 'XL', 'XXL'],
    'enfant': ['6 ans', '8 ans', '10 ans', '12 ans', '14 ans'],
    'unique': ['Unique'],
    'casque': ['S', 'M', 'L'],
    'cadre': ['S', 'M', 'L', 'XL'],
    'cadre_enfant': ['16 pouces', '20 pouces', '24 pouces'],
    'haltere': ['2 kg', '4 kg', '6 kg', '8 kg', '10 kg'],
    'kettlebell': ['8 kg', '12 kg', '16 kg', '20 kg', '24 kg'],
    'disque': ['5 kg', '10 kg', '15 kg', '20 kg'],
    'ballon_foot': ['T3', 'T4', 'T5'],
    'ballon_basket': ['T5', 'T6', 'T7'],
    'ballon_hand': ['T1', 'T2', 'T3'],
    'ballon_rugby': ['T4', 'T5'],
    'ballon_volley': ['T4', 'T5'],
    'grip': ['G1', 'G2', 'G3', 'G4'],
    'balles': ['Tube de 3', 'Tube de 4', 'Lot de 12'],
    'contenance': ['500 ml', '750 ml', '1 L'],
    'tente': ['2 places', '3 places', '4 places'],
    'couchage': ['M', 'L'],
    'palmes': ['34/35', '36/37', '38/39', '40/41', '42/43', '44/45'],
    'gants': ['S', 'M', 'L', 'XL'],
    'chaussettes': ['35-38', '39-42', '43-46'],
}

UNIVERS = [
    ('Running', [
        ('Chaussures de running', [
            dict(nom='Chaussures route', base='Chaussures de running route', tailles='pointures', public=['Homme', 'Femme'],
                 points=['amorti réactif', 'semelle durable', 'mesh respirant', 'drop de 8 mm', 'bonne stabilité']),
            dict(nom='Chaussures trail', base='Chaussures de trail', tailles='pointures', public=['Homme', 'Femme'],
                 points=['crampons de 5 mm', 'pare-pierres', 'accroche sur terrain humide', 'tige renforcée']),
            dict(nom='Chaussures enfant', base='Chaussures de running enfant', tailles='pointures_enfant', public=['Enfant'],
                 points=['légères', 'semelle souple', 'bon maintien']),
        ]),
        ('Vêtements de running', [
            dict(nom='T-shirts', base='T-shirt de running', tailles='vetements', public=['Homme', 'Femme'],
                 points=['séchage rapide', 'coutures plates', 'éléments réfléchissants', 'tissu léger']),
            dict(nom='Shorts', base='Short de running', tailles='vetements', public=['Homme', 'Femme'],
                 points=['poche zippée', 'ceinture élastique', 'slip intégré', 'tissu respirant']),
            dict(nom='Collants et leggings', base='Collant de running', tailles='vetements', public=['Homme', 'Femme'],
                 points=['chaud et respirant', 'poche arrière', 'bandes réfléchissantes']),
            dict(nom='Vestes et coupe-vent', base='Veste coupe-vent de running', tailles='vetements', public=['Homme', 'Femme'],
                 points=['déperlante', 'pliable dans sa poche', 'capuche ajustable', 'zip intégral']),
        ]),
        ('Accessoires de running', [
            dict(nom='Montres GPS', base='Montre GPS', tailles='unique', public=['Mixte'],
                 points=['cardio au poignet', 'GPS précis', 'grande autonomie', 'étanche']),
            dict(nom='Ceintures et porte-gourdes', base='Ceinture de running', tailles='unique', public=['Mixte'],
                 points=['ne rebondit pas', 'poche étanche', 'réglable']),
            dict(nom='Chaussettes', base='Chaussettes de running', tailles='chaussettes', public=['Mixte'],
                 points=['renforts talon et pointe', 'anti-ampoules', 'maintien de la voûte']),
            dict(nom='Casquettes', base='Casquette de running', tailles='unique', public=['Mixte'],
                 points=['visière souple', 'séchage rapide', 'réglable']),
        ]),
    ]),
    ('Fitness', [
        ('Musculation', [
            dict(nom='Haltères et poids', base='Matériel de musculation', tailles='unique', public=['Mixte'],
                 points=['prise en main sûre', 'ne roule pas au sol', 'revêtement résistant']),
            dict(nom='Bancs et barres', base='Matériel de musculation', tailles='unique', public=['Mixte'],
                 points=['structure en acier', 'stable', 'réglable']),
            dict(nom='Élastiques et cross-training', base='Accessoire de cross-training', tailles='unique', public=['Mixte'],
                 points=['plusieurs résistances', 'tout le corps travaille', 'se range partout']),
        ]),
        ('Cardio training', [
            dict(nom='Appareils cardio', base='Appareil de cardio', tailles='unique', public=['Mixte'],
                 points=['résistance réglable', 'écran de suivi', 'silencieux']),
            dict(nom='Cordes à sauter', base='Corde à sauter', tailles='unique', public=['Mixte'],
                 points=['roulements à billes', 'longueur réglable', 'poignées confortables']),
        ]),
        ('Yoga et récupération', [
            dict(nom='Tapis de yoga', base='Tapis de yoga', tailles='unique', public=['Mixte'],
                 points=['antidérapant', 'confortable', 'facile à nettoyer']),
            dict(nom='Massage et récupération', base='Accessoire de massage', tailles='unique', public=['Mixte'],
                 points=['détend les muscles', 'compact', 'facile à utiliser']),
        ]),
        ('Vêtements de fitness', [
            dict(nom='Leggings', base='Legging de fitness', tailles='vetements', public=['Femme'],
                 points=['taille haute', 'opaque', 'séchage rapide']),
            dict(nom='Brassières', base='Brassière de sport', tailles='vetements', public=['Femme'],
                 points=['bon maintien', 'dos nageur', 'tissu respirant']),
            dict(nom='Débardeurs et t-shirts', base='T-shirt de fitness', tailles='vetements', public=['Homme', 'Femme'],
                 points=['coupe ajustée', 'séchage rapide', 'doux']),
        ]),
    ]),
    ('Cyclisme', [
        ('Vélos', [
            dict(nom='Vélos de route', base='Vélo de route', tailles='cadre', public=['Mixte'],
                 points=['cadre aluminium', 'position efficace', 'freins à disque', 'transmission Shimano']),
            dict(nom='VTT', base='VTT', tailles='cadre', public=['Mixte'],
                 points=['fourche suspendue', 'freins à disque', 'pneus crantés', 'nombreuses vitesses']),
            dict(nom='Vélos de ville', base='Vélo de ville', tailles='cadre', public=['Mixte'],
                 points=['garde-boue', 'porte-bagages', 'éclairage intégré', 'béquille']),
            dict(nom='Vélos électriques', base='Vélo électrique', tailles='cadre', public=['Mixte'],
                 points=['grande autonomie', 'moteur 250 W', 'batterie amovible', 'assistance réglable']),
            dict(nom='Vélos enfant', base='Vélo enfant', tailles='cadre_enfant', public=['Enfant'],
                 points=['cadre léger', 'freins faciles à attraper', 'pour progresser']),
        ]),
        ('Casques', [
            dict(nom='Casques route', base='Casque vélo route', tailles='casque', public=['Mixte'],
                 points=['nombreuses aérations', 'molette de réglage', 'coque in-mold', 'normé EN 1078']),
            dict(nom='Casques VTT', base='Casque VTT', tailles='casque', public=['Mixte'],
                 points=['visière réglable', 'protection arrière renforcée', 'système MIPS']),
            dict(nom='Casques urbains et enfant', base='Casque vélo', tailles='casque', public=['Mixte'],
                 points=['taille unique réglable', 'visière', 'aérations']),
        ]),
        ('Équipement du cycliste', [
            dict(nom='Cuissards', base='Cuissard vélo', tailles='vetements', public=['Homme', 'Femme'],
                 points=['peau de chamois', 'bandes antiglisse', 'compression légère']),
            dict(nom='Lunettes vélo', base='Lunettes de sport', tailles='unique', public=['Mixte'],
                 points=['protection UV', 'légères', 'branches antiglisse']),
            dict(nom='Pluie et visibilité', base='Équipement du cycliste', tailles='unique', public=['Mixte'],
                 points=['bien vu de loin', 'léger', 'se range facilement']),
        ]),
        ('Accessoires vélo', [
            dict(nom='Éclairages', base='Éclairage vélo', tailles='unique', public=['Mixte'],
                 points=['rechargeable USB', 'plusieurs modes', 'fixation sans outil']),
            dict(nom='Pompes', base='Pompe à vélo', tailles='unique', public=['Mixte'],
                 points=['toutes valves', 'compacte', 'facile à emporter']),
            dict(nom='Antivols et bidons', base='Accessoire vélo', tailles='unique', public=['Mixte'],
                 points=['solide', 'pratique', 'se fixe au vélo']),
        ]),
    ]),
    ('Randonnée', [
        ('Chaussures de randonnée', [
            dict(nom='Chaussures montagne', base='Chaussures de randonnée', tailles='pointures', public=['Homme', 'Femme'],
                 points=['imperméables', 'semelle crantée', 'pare-pierres', 'bon maintien']),
            dict(nom='Sandales de marche', base='Sandales de randonnée', tailles='pointures', public=['Homme', 'Femme'],
                 points=['sangles réglables', 'semelle amortissante', 'séchage rapide']),
        ]),
        ('Sacs à dos', [
            dict(nom='Sacs de randonnée', base='Sac à dos de randonnée', tailles='unique', public=['Mixte'],
                 points=['dos ventilé', 'compatible poche à eau', 'ceinture rembourrée']),
        ]),
        ('Vêtements de randonnée', [
            dict(nom='Vestes imperméables', base='Veste de randonnée', tailles='vetements', public=['Homme', 'Femme'],
                 points=['déperlante', 'coupe-vent', 'capuche réglable']),
            dict(nom='Polaires', base='Polaire de randonnée', tailles='vetements', public=['Homme', 'Femme'],
                 points=['chaude et légère', 'col montant', 'poches zippées']),
            dict(nom='Pantalons', base='Pantalon de randonnée', tailles='vetements', public=['Homme', 'Femme'],
                 points=['tissu stretch', 'déperlant', 'poches zippées']),
        ]),
        ('Camping et bivouac', [
            dict(nom='Tentes', base='Tente de camping', tailles='unique', public=['Mixte'],
                 points=['montage rapide', 'double toit', 'imperméable']),
            dict(nom='Matelas et couchage', base='Couchage de camping', tailles='unique', public=['Mixte'],
                 points=['confortable', 'isolant', 'housse de rangement']),
            dict(nom='Réchauds', base='Réchaud de camping', tailles='unique', public=['Mixte'],
                 points=['allumage facile', 'stable', 'compact']),
        ]),
        ('Accessoires de randonnée', [
            dict(nom='Lampes frontales', base='Lampe frontale', tailles='unique', public=['Mixte'],
                 points=['rechargeable', 'éclairage puissant', 'étanche']),
            dict(nom='Gourdes', base='Gourde', tailles='unique', public=['Mixte'],
                 points=['sans BPA', 'bouchon étanche', 'facile à nettoyer']),
            dict(nom='Bâtons et couteaux', base='Accessoire de randonnée', tailles='unique', public=['Mixte'],
                 points=['robuste', 'léger', 'indispensable en balade']),
        ]),
    ]),
    ('Natation', [
        ('Maillots de bain', [
            dict(nom='Maillots femme', base='Maillot de bain une pièce', tailles='vetements', public=['Femme'],
                 points=['résistant au chlore', 'dos nageur', 'bon maintien']),
            dict(nom='Maillots homme', base='Jammer de natation', tailles='vetements', public=['Homme'],
                 points=['résistant au chlore', 'cordon de serrage', 'séchage rapide']),
            dict(nom='Maillots enfant', base='Maillot de bain enfant', tailles='enfant', public=['Enfant'],
                 points=['résistant au chlore', 'doux', 'tient bien en place']),
        ]),
        ('Lunettes et bonnets', [
            dict(nom='Lunettes de natation', base='Lunettes de natation', tailles='unique', public=['Mixte'],
                 points=['anti-buée', 'champ de vision large', 'joint confortable']),
            dict(nom='Bonnets', base='Bonnet de bain', tailles='unique', public=['Mixte'],
                 points=['silicone souple', 'ne tire pas les cheveux', 'hydrodynamique']),
        ]),
        ('Accessoires de natation', [
            dict(nom='Palmes et accessoires', base='Accessoire de natation', tailles='unique', public=['Mixte'],
                 points=['pour l\'entraînement', 'confortable', 'résistant au chlore']),
            dict(nom='Serviettes', base='Serviette de bain', tailles='unique', public=['Mixte'],
                 points=['absorbante', 'sèche vite', 'douce']),
        ]),
    ]),
    ('Sports collectifs', [
        ('Football', [
            dict(nom='Chaussures de football', base='Chaussures de football', tailles='pointures', public=['Homme', 'Enfant'],
                 points=['terrain sec', 'toucher de balle', 'tige légère']),
            dict(nom='Ballons et protège-tibias', base='Équipement de football', tailles='unique', public=['Mixte'],
                 points=['résistant', 'pour l\'entraînement', 'bon rapport qualité-prix']),
            dict(nom='Maillots de football', base='Maillot de football', tailles='vetements', public=['Homme', 'Enfant'],
                 points=['tissu respirant', 'séchage rapide', 'coupe officielle']),
        ]),
        ('Basketball', [
            dict(nom='Chaussures de basket', base='Chaussures de basket', tailles='pointures', public=['Mixte'],
                 points=['maintien de la cheville', 'amorti', 'adhérence']),
            dict(nom='Ballons et paniers de basket', base='Équipement de basket', tailles='unique', public=['Mixte'],
                 points=['grip', 'intérieur et extérieur', 'rebond régulier']),
        ]),
        ('Rugby et handball', [
            dict(nom='Ballons de rugby', base='Ballon de rugby', tailles='ballon_rugby', public=['Mixte'],
                 points=['grip', 'résistant', 'valve protégée']),
            dict(nom='Ballons de handball', base='Ballon de handball', tailles='ballon_hand', public=['Mixte'],
                 points=['bonne prise en main', 'résistant', 'rebond régulier']),
        ]),
    ]),
    ('Sports de raquette', [
        ('Tennis', [
            dict(nom='Raquettes de tennis', base='Raquette de tennis', tailles='grip', public=['Mixte'],
                 points=['bon contrôle', 'puissance', 'confortable']),
            dict(nom='Balles de tennis', base='Balles de tennis', tailles='unique', public=['Mixte'],
                 points=['toutes surfaces', 'rebond régulier', 'durables']),
            dict(nom='Sacs de tennis', base='Sac de tennis', tailles='unique', public=['Mixte'],
                 points=['compartiment raquettes', 'poche chaussures', 'bretelles rembourrées']),
            dict(nom='Chaussures de tennis', base='Chaussures de tennis', tailles='pointures', public=['Homme'],
                 points=['toutes surfaces', 'renfort de pointe', 'stabilité latérale']),
        ]),
        ('Padel', [
            dict(nom='Raquettes de padel', base='Raquette de padel', tailles='unique', public=['Mixte'],
                 points=['bon équilibre', 'mousse EVA', 'cadre renforcé']),
            dict(nom='Balles et chaussures de padel', base='Équipement de padel', tailles='unique', public=['Mixte'],
                 points=['rebond régulier', 'durables', 'adhérence']),
        ]),
        ('Tennis de table', [
            dict(nom='Raquettes de ping-pong', base='Raquette de tennis de table', tailles='unique', public=['Mixte'],
                 points=['effet', 'contrôle', 'pour jouer en famille']),
        ]),
    ]),
]
