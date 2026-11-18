# Génère app/Script bdd/historique_ventes.sql : un an de ventes réalistes (saisonnalité), dates relatives.
import random, sys
random.seed(2026)

# Variantes du jeu de test de l'équipe (sporteo_mlr1.sql) : id -> (produit, prix vente, prix achat, univers)
V = {
 1:(1,129.90,65.00,'run'), 2:(1,129.90,65.00,'run'), 3:(1,129.90,65.00,'run'),
 4:(2,99.90,50.00,'run'), 5:(2,99.90,50.00,'run'),
 6:(3,29.90,10.00,'run'), 7:(3,29.90,10.00,'run'), 8:(3,29.90,10.00,'run'),
 9:(4,39.90,20.00,'fit'),
 10:(5,59.90,25.00,'velo'), 11:(5,59.90,25.00,'velo'),
 12:(6,149.90,75.00,'rando'), 13:(6,149.90,75.00,'rando'),
 14:(7,34.90,14.00,'nat'), 15:(7,34.90,14.00,'nat'),
 16:(8,24.90,9.00,'co'),
 17:(9,179.90,95.00,'raq'), 18:(9,179.90,95.00,'raq'),
}
# Poids de chaque univers selon le mois (été : vélo/natation ; rentrée : équipement ; hiver : fitness)
def poids(univers, mois):
    base = {'run':5,'fit':3,'velo':2,'rando':2,'nat':2,'co':2,'raq':1}[univers]
    if univers in ('velo','nat') and mois in (6,7,8): base *= 3
    if univers == 'fit' and mois in (1,2,11,12): base *= 3
    if univers in ('co','run') and mois == 9: base *= 2
    if univers == 'rando' and mois in (5,6,9): base *= 2
    return base

clients = [5,6,7,20,21,22,23,24, None, None, None]
lignes_sql = []
commandes = []
lignes = []
idc = 1001
# Une commande tous les ~2,5 jours en moyenne sur 365 jours, plus dense ces dernières semaines
for jours_avant in range(365, -1, -1):
    n = 0
    r = random.random()
    if jours_avant <= 30: n = 1 if r < 0.75 else 2
    else: n = 1 if r < 0.42 else 0
    for _ in range(n):
        mois_approx = ((11 - (jours_avant // 30)) - 1) % 12 + 1   # mois d'aujourd'hui (novembre) en arrière
        heure = random.randint(9, 19); minute = random.choice([0,5,10,15,20,25,30,35,40,45,50,55])
        client = random.choice(clients)
        en_ligne = client is not None and random.random() < 0.35
        magasin = random.choice([1,1,2])           # Paris vend un peu plus que Lyon
        vendeur = None if en_ligne else (3 if magasin == 1 else 4)
        if jours_avant <= 2: statut = random.choice(['PAYEE','PREPAREE','TERMINEE'])
        elif jours_avant <= 6: statut = random.choice(['PREPAREE','TERMINEE','TERMINEE'])
        else: statut = 'ANNULEE' if random.random() < 0.05 else 'TERMINEE'
        paiement = 'CB' if en_ligne or random.random() < 0.8 else 'ESPECES'
        if jours_avant == 0:
            # Aujourd'hui : toujours AVANT l'heure de l'import (jamais de vente dans le futur)
            quand = f"NOW() - INTERVAL {random.randint(20, 240)} MINUTE"
        else:
            quand = f"CURDATE() - INTERVAL {jours_avant} DAY + INTERVAL '{heure}:{minute:02d}' HOUR_MINUTE"
        commandes.append(f" ({idc}, {client if client else 'NULL'}, {vendeur if vendeur else 'NULL'}, {magasin}, {quand}, '{statut}', '{paiement}')")
        choix = list(V.keys())
        w = [poids(V[v][3], mois_approx) for v in choix]
        nb = 1 if random.random() < 0.6 else random.choice([2,2,3])
        pris = set()
        for _ in range(nb):
            v = random.choices(choix, weights=w)[0]
            if v in pris: continue
            pris.add(v)
            q = 1 if random.random() < 0.8 else 2
            _, pv, pa, _ = V[v]
            lignes.append(f" ({idc}, {v}, {q}, {pv:.2f}, {pa:.2f})")
        idc += 1

entete = """-- =============================================================================
--  SPORTEO - Historique de ventes (pour les tableaux de bord, EF-D-01 à 08)
--  À exécuter APRÈS sporteo_mlr1.sql et jeu_test_mission1.sql.
--  Fichier GÉNÉRÉ par outils/generer_historique.py : modifier le script Python, pas ce fichier.
--
--  ~1 an de commandes sur les produits 1 à 9 du jeu de test, avec une saisonnalité réaliste
--  (été : vélo et natation ; rentrée : running et sports collectifs ; hiver : fitness).
--  Les dates sont RELATIVES au jour de l'import (CURDATE() - INTERVAL n DAY) : le tableau de bord
--  a toujours des chiffres pour « aujourd'hui », « cette semaine », « ce mois-ci », « cette année ».
--
--  Ce script NE TOUCHE PAS au stock : les démos de review (Missions 2 et 3) restent valables.
--  Il ajoute 5 clients (mot de passe : « password ») pour mesurer l'arrivée de nouveaux clients.
--  Peut être relancé sans erreur (INSERT IGNORE).
-- =============================================================================

USE sporteo;

INSERT IGNORE INTO UTILISATEUR
 (ID_UTILISATEUR, ID_ROLE, EMAIL_UTILISATEUR, MDP_UTILISATEUR, NOM_UTILISATEUR, PRENOM_UTILISATEUR,
  ADRESSE_UTILISATEUR, CODEPOSTAL_UTILISATEUR, DATE_INSCRIPTION, CONSENTEMENT_RGPD, DATE_CONSENTEMENT) VALUES
 (20, 1, 'tom.girard@example.com',   '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Girard', 'Tom',    '3 rue Oberkampf',   '75011', CURDATE() - INTERVAL 300 DAY, 1, CURDATE() - INTERVAL 300 DAY),
 (21, 1, 'ines.robert@example.com',  '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Robert', 'Inès',   '7 quai Saint-Antoine','69002', CURDATE() - INTERVAL 150 DAY, 1, CURDATE() - INTERVAL 150 DAY),
 (22, 1, 'yanis.fontaine@example.com','$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Fontaine','Yanis', '18 rue de Lyon',    '75012', CURDATE() - INTERVAL 60 DAY,  1, CURDATE() - INTERVAL 60 DAY),
 (23, 1, 'chloe.mercier@example.com','$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Mercier','Chloé',  '2 place Bellecour', '69002', CURDATE() - INTERVAL 12 DAY,  1, CURDATE() - INTERVAL 12 DAY),
 (24, 1, 'adam.lambert@example.com', '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Lambert','Adam',   '40 avenue Jaurès',  '75019', CURDATE() - INTERVAL 2 DAY,   1, CURDATE() - INTERVAL 2 DAY);

INSERT IGNORE INTO CLIENT (ID_UTILISATEUR, ANNIV_CLIENT) VALUES
 (20, '1990-05-11'), (21, '1987-09-23'), (22, '2000-01-30'), (23, '1996-12-04'), (24, '2003-06-17');

-- Les clients du jeu de test (Emma, Hugo, Léa) achètent depuis plus d'un an : on recule leur date
-- d'inscription (sinon elle vaut le jour de l'import et ils compteraient comme « nouveaux clients »).
UPDATE UTILISATEUR SET DATE_INSCRIPTION = CURDATE() - INTERVAL 420 DAY WHERE ID_UTILISATEUR = 5;
UPDATE UTILISATEUR SET DATE_INSCRIPTION = CURDATE() - INTERVAL 400 DAY WHERE ID_UTILISATEUR = 6;
UPDATE UTILISATEUR SET DATE_INSCRIPTION = CURDATE() - INTERVAL 380 DAY WHERE ID_UTILISATEUR = 7;

"""
sql = entete
sql += "INSERT IGNORE INTO COMMANDE (ID_COMMANDE, ID_CLIENT, ID_VENDEUR, ID_MAGASIN, DATE_COMMANDE, STATUT, MODE_PAIEMENT) VALUES\n"
sql += ",\n".join(commandes) + ";\n\n"
sql += "INSERT IGNORE INTO LIGNE_COMMANDE (ID_COMMANDE, ID_VARIANT, QUANTITE, PRIX_UNITAIRE, PRIX_ACHAT_UNITAIRE) VALUES\n"
sql += ",\n".join(lignes) + ";\n"
open(sys.argv[1], 'w', encoding='utf-8', newline='\n').write(sql)
print(len(commandes), 'commandes,', len(lignes), 'lignes')
