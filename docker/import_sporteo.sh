#!/bin/bash
# Import des scripts SQL de app/Script bdd, dans l'ordre, en UTF-8 (sinon les accents sont cassés).
# Lancé automatiquement par MySQL au PREMIER démarrage du conteneur (volume vide).
set -e
importer() {
  echo "Import de $1"
  mysql --protocol=socket -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set=utf8mb4 < "/sql-sporteo/$1"
}
importer sporteo_mlr1.sql          # 1. structure, rôles, magasins, compte MySQL de l'appli
importer comptes.sql               # 2. root + 1 vendeur et 1 client par magasin
# Les codes vendeur : fichier gardé sur le PC, jamais envoyé sur GitHub (.gitignore)
if [ -f /sql-sporteo/codes_vendeur.local.sql ]; then
  importer codes_vendeur.local.sql
fi
importer catalogue.sql             # 3. 354 vrais produits avec photo officielle, variantes, stock des 2 magasins, avis
importer historique_ventes.sql     # 4. deux ans de ventes, mouvements de stock, envies, paniers
